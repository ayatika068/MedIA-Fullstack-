package com.MedIA.backend.controllers;

import com.MedIA.backend.dto.ResumeResponse;
import com.MedIA.backend.services.ResumeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/resume")
@CrossOrigin(originPatterns = "*")
public class ResumeController {

    private static final Logger logger = LoggerFactory.getLogger(ResumeController.class);

    @Autowired
    private ResumeService resumeService;

    /**
     * Génère un résumé médical IA pour un patient.
     *
     * GET /api/resume/patient/{id}?role=MEDECIN
     */
    @GetMapping("/patient/{id}")
    public ResponseEntity<ResumeResponse> resumePatient(
            @PathVariable Long id,
            @RequestParam(value = "role", defaultValue = "MEDECIN") String role) {

        try {
            if (id == null || id <= 0) {
                return ResponseEntity.badRequest()
                        .body(new ResumeResponse(null, false, "ID patient invalide."));
            }

            ResumeResponse response = resumeService.genererResume(id, role);

            if (!response.isSuccess()) {
                return ResponseEntity.status(500).body(response);
            }

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Paramètre invalide pour le résumé patient id={} : {}", id, e.getMessage());
            return ResponseEntity.badRequest()
                    .body(new ResumeResponse(null, false, "Paramètre invalide : " + e.getMessage()));

        } catch (Exception e) {
            logger.error("Erreur inattendue dans ResumeController pour patient id={}", id, e);
            return ResponseEntity.status(500)
                    .body(new ResumeResponse(null, false, "Erreur serveur inattendue : " + e.getMessage()));
        }
    }
}
