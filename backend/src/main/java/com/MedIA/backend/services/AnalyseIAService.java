package com.MedIA.backend.services;

import com.MedIA.backend.entities.AnalyseIA;
import com.MedIA.backend.entities.Consultation;
import com.MedIA.backend.enums.TypeAnalyse;
import com.MedIA.backend.repositories.ConsultationRepository;
import com.MedIA.backend.repositories.AnalyseIARepository;
import com.MedIA.backend.dto.ImageAnalysisResult;
import com.MedIA.backend.services.external.MedicalImageAiClient;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Service
public class AnalyseIAService {

    @Autowired
    private AnalyseIARepository analyseIARepository;

    @Autowired
    private ConsultationRepository consultationRepository;

    @Autowired
    private MedicalImageAiClient medicalImageAiClient;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${media.upload.dir:uploads/medical-images}")
    private String uploadDir;

    // Sauvegarder une analyse générée par l'IA dans l'historique
    public AnalyseIA enregistrerAnalyse(AnalyseIA analyse) {
        return analyseIARepository.save(analyse);
    }

    // Récupérer les analyses de type TEXTE / ASSISTANT
    public List<AnalyseIA> obtenirAnalysesParType(TypeAnalyse type) {
        return analyseIARepository.findByTypeAnalyse(type);
    }

    public AnalyseIA analyserImage(MultipartFile image, Long consultationId, String typeImage) {
        if (image == null || image.isEmpty()) {
            throw new IllegalArgumentException("Veuillez envoyer une image medicale.");
        }

        Consultation consultation = consultationRepository.findById(consultationId)
            .orElseThrow(() -> new IllegalArgumentException("Consultation introuvable."));

        String storedPath = stockerImage(image);
        ImageAnalysisResult result = medicalImageAiClient.analyser(image, typeImage);

        AnalyseIA analyse = new AnalyseIA();
        analyse.setTypeAnalyse(TypeAnalyse.IMAGE);
        analyse.setConsultation(consultation);
        analyse.setDonneesEntree(toJson(new ImageInputMetadata(
            image.getOriginalFilename(),
            image.getContentType(),
            image.getSize(),
            storedPath,
            typeImage
        )));
        analyse.setResultatIA(toJson(result));
        analyse.setDiagnosticSuggere(result != null ? result.prediction() : "Analyse indisponible");
        analyse.setTauxCertitude(result != null ? result.confiance() : 0.0);

        return analyseIARepository.save(analyse);
    }

    private String stockerImage(MultipartFile image) {
        try {
            Path uploadPath = Path.of(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);

            String originalName = image.getOriginalFilename() == null ? "image" : image.getOriginalFilename();
            String extension = "";
            int dotIndex = originalName.lastIndexOf('.');
            if (dotIndex >= 0) {
                extension = originalName.substring(dotIndex);
            }

            String fileName = UUID.randomUUID() + extension;
            Path destination = uploadPath.resolve(fileName).normalize();
            Files.copy(image.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
            return destination.toString();
        } catch (IOException ex) {
            throw new IllegalStateException("Impossible de stocker l'image medicale.", ex);
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            return "{}";
        }
    }

    private record ImageInputMetadata(
        String nomFichier,
        String contentType,
        long tailleOctets,
        String cheminStockage,
        String typeImage
    ) {
    }
}
