package com.MedIA.backend.services;

import com.MedIA.backend.dto.ResumeResponse;
import com.MedIA.backend.entities.Consultation;
import com.MedIA.backend.entities.Patient;
import com.MedIA.backend.repositories.ConsultationRepository;
import com.MedIA.backend.repositories.PatientRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class ResumeService {

    private static final Logger logger = LoggerFactory.getLogger(ResumeService.class);

    @Value("${groq.api.key}")
    private String apiKey;

    @Value("${spring.ai.openai.chat.options.model:llama-3.3-70b-specdec}")
    private String groqModel;

    private static final String GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";

    private final RestTemplate restTemplate = new RestTemplate();

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private ConsultationRepository consultationRepository;

    /**
     * Génère un résumé médical structuré pour un patient donné
     * en s'appuyant sur son historique de consultations.
     */
    public ResumeResponse genererResume(Long patientId, String role) {

        // 1. Récupérer le patient
        Patient patient;
        try {
            patient = patientRepository.findById(patientId)
                    .orElseThrow(() -> new IllegalArgumentException("Patient introuvable avec l'id : " + patientId));
        } catch (IllegalArgumentException e) {
            logger.warn("Patient introuvable : {}", e.getMessage());
            return new ResumeResponse(null, false, e.getMessage());
        } catch (Exception e) {
            logger.error("Erreur base de données pour patient id={}", patientId, e);
            return new ResumeResponse(null, false, "Erreur base de données : " + e.getMessage());
        }

        // 2. Récupérer l'historique des consultations
        List<Consultation> consultations;
        try {
            consultations = consultationRepository.findByPatientId(patientId);
        } catch (Exception e) {
            logger.error("Erreur récupération consultations pour patient id={}", patientId, e);
            return new ResumeResponse(null, false, "Erreur récupération des consultations : " + e.getMessage());
        }

        // 3. Construire le contenu texte
        String contenu;
        try {
            contenu = buildContenuPatient(patient, consultations);
        } catch (Exception e) {
            logger.error("Erreur construction contenu patient id={}", patientId, e);
            return new ResumeResponse(null, false, "Erreur construction du contenu : " + e.getMessage());
        }

        // 4. Appeler l'IA Groq
        try {
            return appelGroq(contenu, role, patient);
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            String errorBody = e.getResponseBodyAsString();
            logger.error("Erreur HTTP Groq ({}) pour patient id={} : {}", e.getStatusCode(), patientId, errorBody);
            if (e.getStatusCode().value() == 401) {
                return new ResumeResponse(null, false,
                        "Clé API Groq invalide. Vérifiez votre clé sur https://console.groq.com/keys");
            }
            return new ResumeResponse(null, false,
                    "Erreur API Groq (" + e.getStatusCode() + ") : " + errorBody);
        } catch (org.springframework.web.client.ResourceAccessException e) {
            logger.error("Timeout ou réseau inaccessible pour Groq, patient id={}", patientId, e);
            return new ResumeResponse(null, false,
                    "Impossible de joindre l'API Groq (timeout ou réseau) : " + e.getMessage());
        } catch (Exception e) {
            logger.error("Erreur inattendue lors de l'appel Groq pour patient id={}", patientId, e);
            return new ResumeResponse(null, false,
                    "Erreur lors de la génération du résumé : " + e.getMessage());
        }
    }

    private String buildContenuPatient(Patient patient, List<Consultation> consultations) {
        StringBuilder sb = new StringBuilder();

        // Informations patient
        sb.append("=== INFORMATIONS PATIENT ===\n");
        sb.append("Nom : ").append(patient.getNom()).append(" ").append(patient.getPrenom()).append("\n");
        sb.append("Date de naissance : ").append(patient.getDateNaissance()).append("\n");
        sb.append("Genre : ").append(patient.getGenre()).append("\n");
        if (patient.getTelephone() != null) {
            sb.append("Téléphone : ").append(patient.getTelephone()).append("\n");
        }
        if (patient.getVille() != null) {
            sb.append("Ville : ").append(patient.getVille()).append("\n");
        }

        // Historique des consultations
        sb.append("\n=== HISTORIQUE DES CONSULTATIONS (").append(consultations.size()).append(") ===\n");

        if (consultations.isEmpty()) {
            sb.append("Aucune consultation enregistrée.\n");
        } else {
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            int idx = 1;
            for (Consultation c : consultations) {
                sb.append("\n--- Consultation #").append(idx++).append(" ---\n");
                sb.append("Date : ").append(c.getDate() != null ? c.getDate().format(fmt) : "Non précisée").append("\n");

                if (c.getConstantesSaisies() != null && !c.getConstantesSaisies().isBlank()) {
                    sb.append("Constantes / Observations : ").append(c.getConstantesSaisies()).append("\n");
                }
                if (c.getRapportMedecin() != null && !c.getRapportMedecin().isBlank()) {
                    sb.append("Rapport médecin : ").append(c.getRapportMedecin()).append("\n");
                }
            }
        }

        // Tronquer si trop long pour l'API
        String result = sb.toString();
        if (result.length() > 5000) {
            result = result.substring(0, 5000) + "\n[... données tronquées ...]";
        }
        return result;
    }

    private ResumeResponse appelGroq(String contenu, String role, Patient patient) {
        if (apiKey == null || apiKey.isBlank()) {
            return new ResumeResponse(null, false, "Clé API Groq manquante dans application.properties.");
        }

        String roleContext = switch (role != null ? role : "") {
            case "MEDECIN"   -> "Tu t'adresses à un médecin praticien.";
            case "INFIRMIER" -> "Tu t'adresses à un infirmier ou une infirmière.";
            case "ADMIN"     -> "Tu t'adresses à un administrateur médical.";
            default          -> "Tu t'adresses à un professionnel de santé.";
        };

        String systemPrompt =
                "Tu es MedIA Assistant, une intelligence artificielle médicale professionnelle. " +
                roleContext +
                " Réponds toujours en français, avec un langage médical clair et précis. " +
                "Tu génères des résumés médicaux structurés à partir des données d'un patient. " +
                "Structure ta réponse ainsi :\n" +
                "1. Identité du patient\n" +
                "2. Nombre de consultations\n" +
                "3. Motifs / Diagnostics principaux\n" +
                "4. Traitements et prescriptions mentionnés\n" +
                "5. Évolution clinique observée\n" +
                "6. Points d'attention et recommandations\n";

        String userMessage = "Voici les données médicales du patient " +
                patient.getNom() + " " + patient.getPrenom() +
                ". Génère un résumé médical structuré et professionnel :\n\n" + contenu;

        Map<String, Object> body = Map.of(
                "model", groqModel,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user",   "content", userMessage)
                ),
                "temperature", 0.3,
                "max_tokens", 2048
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + apiKey);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        logger.info("Appel Groq pour résumé patient id={}", patient.getId());

        ResponseEntity<Map> response = restTemplate.postForEntity(GROQ_URL, entity, Map.class);

        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            List<?> choices = (List<?>) response.getBody().get("choices");
            if (choices != null && !choices.isEmpty()) {
                Map<?, ?> choice    = (Map<?, ?>) choices.get(0);
                Map<?, ?> messageObj = (Map<?, ?>) choice.get("message");
                if (messageObj != null) {
                    String resumeText = (String) messageObj.get("content");
                    return new ResumeResponse(resumeText, true, null);
                }
            }
        }

        return new ResumeResponse(null, false, "Réponse invalide reçue de l'API Groq.");
    }
}
