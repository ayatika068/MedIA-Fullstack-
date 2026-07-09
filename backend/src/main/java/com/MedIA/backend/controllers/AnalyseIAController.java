package com.MedIA.backend.controllers;

import com.MedIA.backend.dto.ImageAnalysisResponse;
import com.MedIA.backend.dto.ImageAnalysisResult;
import com.MedIA.backend.entities.AnalyseIA;
import com.MedIA.backend.services.AnalyseIAService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/ia")
@CrossOrigin(originPatterns = "*")
public class AnalyseIAController {

    @Autowired
    private AnalyseIAService iaService;

    @Autowired
    private ObjectMapper objectMapper;

    // Endpoint pour envoyer une demande à l'assistant médical IA
    @PostMapping("/analyser-texte")
    public ResponseEntity<AnalyseIA> analyserSymptomes(@RequestBody AnalyseIA requeteAnalyse) {
        // Pour l'instant, on simule la structure de réponse de l'IA
        requeteAnalyse.setResultatIA("Compte tenu du profil et de la symptomatologie, je recommande : ECG 12 dérivations en priorité");
        requeteAnalyse.setTauxCertitude(96.4);

        AnalyseIA reponseSauvegardee = iaService.enregistrerAnalyse(requeteAnalyse);
        return ResponseEntity.ok(reponseSauvegardee);
    }

    @PostMapping("/analyser-image")
    public ResponseEntity<ImageAnalysisResponse> analyserImage(
        @RequestParam("image") MultipartFile image,
        @RequestParam("consultationId") Long consultationId,
        @RequestParam(value = "typeImage", defaultValue = "RADIOGRAPHIE") String typeImage
    ) {
        AnalyseIA analyse = iaService.analyserImage(image, consultationId, typeImage);
        ImageAnalysisResult resultat = lireResultat(analyse.getResultatIA());
        return ResponseEntity.ok(new ImageAnalysisResponse(analyse, resultat));
    }

    private ImageAnalysisResult lireResultat(String json) {
        try {
            return objectMapper.readValue(json, ImageAnalysisResult.class);
        } catch (Exception ex) {
            return null;
        }
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", ex.getMessage()));
    }
}
