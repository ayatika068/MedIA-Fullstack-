package com.MedIA.backend.services;

import com.MedIA.backend.dto.AssistantRequest;
import com.MedIA.backend.dto.AssistantResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Service
public class AssistantService {

    private static final Logger logger = LoggerFactory.getLogger(AssistantService.class);

    @Value("${groq.api.key}")
    private String apiKey;

    @Value("${spring.ai.openai.chat.options.model:llama-3.3-70b-specdec}")
    private String groqModel;

    private static final String GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";

    private final RestTemplate restTemplate = new RestTemplate();

    public AssistantResponse process(AssistantRequest request) {
        try {
            if (apiKey == null || apiKey.isBlank()) {
                logger.error("Cle API Groq manquante dans application.properties");
                return new AssistantResponse(null, false,
                        "La cle API Groq n'est pas configuree dans application.properties.");
            }

            String modeEffectif = request.getMode();

            String systemPrompt = buildSystemPrompt(modeEffectif, request.getRole());
            String userMessage  = buildUserMessage(modeEffectif, request.getMessage());

            logger.info("Appel Groq API - mode: {}, modele: {}", modeEffectif, groqModel);

            Map<String, Object> body = Map.of(
                    "model", groqModel,
                    "messages", List.of(
                            Map.of("role", "system", "content", systemPrompt),
                            Map.of("role", "user",   "content", userMessage)
                    ),
                    "temperature", 0.4,
                    "max_tokens", 2048
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);


            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

            long start = System.currentTimeMillis();

            ResponseEntity<Map> response = restTemplate.postForEntity(GROQ_URL, entity, Map.class);

            logger.info("Groq response time: {} ms",
                    System.currentTimeMillis() - start);

            logger.info("Reponse Groq recue - status: {}", response.getStatusCode());

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                List<?> choices = (List<?>) response.getBody().get("choices");
                if (choices != null && !choices.isEmpty()) {
                    Map<?, ?> choice = (Map<?, ?>) choices.get(0);
                    Map<?, ?> messageObj = (Map<?, ?>) choice.get("message");
                    if (messageObj != null) {
                        String responseText = (String) messageObj.get("content");
                        return new AssistantResponse(responseText, true, null);
                    }
                }
            }

            logger.warn("Reponse Groq invalide ou vide : {}", response.getBody());
            return new AssistantResponse(null, false, "Reponse invalide recue de l'API Groq.");

        } catch (org.springframework.web.client.HttpClientErrorException e) {
            String errorBody = e.getResponseBodyAsString();
            logger.error("Erreur HTTP Groq ({}) : {}", e.getStatusCode(), errorBody);

            if (e.getStatusCode().value() == 401) {
                return new AssistantResponse(null, false,
                        "Cle API Groq invalide. Verifiez votre cle sur https://console.groq.com/keys");
            }
            return new AssistantResponse(null, false, "Erreur API Groq (" + e.getStatusCode() + ") : " + errorBody);

        } catch (Exception e) {
            logger.error("Erreur inattendue dans AssistantService", e);
            return new AssistantResponse(null, false, "Erreur serveur : " + e.getMessage());
        }
    }

    private String buildSystemPrompt(String mode, String role) {
        String roleContext;
        switch (role != null ? role : "") {
            case "MEDECIN":
                roleContext = "Tu t'adresses a un medecin praticien.";
                break;
            case "INFIRMIER":
                roleContext = "Tu t'adresses a un infirmier ou une infirmiere.";
                break;
            case "ADMIN":
                roleContext = "Tu t'adresses a un administrateur medical.";
                break;
            default:
                roleContext = "Tu t'adresses a un professionnel de sante.";
        }

        String base = "Tu es MedIA Assistant, une intelligence artificielle medicale professionnelle. "
                + roleContext
                + " Reponds toujours en francais, avec un langage medical clair et precis. "
                + "Ne donne jamais de conseil medical direct au patient, tu assistes les professionnels de sante.";

        switch (mode != null ? mode : "") {
            case "question":
                return base + " Reponds aux questions medicales avec des explications claires, cite des references medicales si pertinent, et indique les limites de tes reponses.";
            case "compte_rendu":
                return base + " Tu aides a rediger des comptes rendus medicaux professionnels et structures. Structure toujours avec : En-tete, Motif de consultation, Examen clinique, Diagnostic, Conduite a tenir, Conclusion.";
            case "analyse":
                return base + " Tu expliques des resultats d'analyses biologiques ou d'imagerie medicale de facon claire pour le professionnel. Indique les valeurs normales, les ecarts significatifs et leurs implications cliniques possibles.";
            case "ordonnance":
                return base + " Tu aides a generer des ordonnances medicales structurees. Format : Nom du medicament, Dosage, Posologie, Duree, Instructions. Rappelle toujours que l'ordonnance doit etre validee et signee par le medecin.";
            case "lettre":
                return base + " Tu rediges des lettres medicales professionnelles : lettres de reference, courriers aux specialistes, lettres d'hospitalisation. Utilise un format formel avec objet, corps structure et formule de politesse.";
            case "resume_pdf":
                return base + " Tu analyses un document medical (PDF) et tu produis un resume medical structure et complet. Structure ta reponse avec : Type de document, Patient si mentionne, Motif ou Diagnostic principal, Elements cles (examens, resultats, traitements), Conclusions et recommandations. Sois precis, concis et professionnel.";
            default:
                return base;
        }
    }

    private String buildUserMessage(String mode, String message) {
        switch (mode != null ? mode : "") {
            case "compte_rendu":
                return "Redige un compte rendu medical professionnel base sur ces informations : " + message;
            case "analyse":
                return "Explique ces resultats d'analyse medicale : " + message;
            case "ordonnance":
                return "Genere une ordonnance medicale pour : " + message;
            case "lettre":
                return "Redige une lettre medicale professionnelle pour : " + message;
            case "resume_pdf":
                return "Voici le contenu extrait d'un document medical PDF. Fais-en un resume medical structure et professionnel :\n\n" + message;
            default:
                return message;
        }
    }
}