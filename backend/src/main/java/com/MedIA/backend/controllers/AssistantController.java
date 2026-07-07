package com.MedIA.backend.controllers;

import com.MedIA.backend.dto.AssistantRequest;
import com.MedIA.backend.dto.AssistantResponse;
import com.MedIA.backend.services.AssistantService;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/assistant")
@CrossOrigin(originPatterns = "*")
public class AssistantController {

    @Autowired
    private AssistantService assistantService;

    @PostMapping("/ask")
    public ResponseEntity<AssistantResponse> askAssistant(@RequestBody AssistantRequest request) {
        AssistantResponse response = assistantService.process(request);
        if (!response.isSuccess()) {
            return ResponseEntity.status(500).body(response);
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/resume-pdf")
    public ResponseEntity<AssistantResponse> resumePdf(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "role", defaultValue = "MEDECIN") String role) {

        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(new AssistantResponse(null, false, "Fichier vide."));
            }

            String contentType = file.getContentType();
            if (contentType == null || !contentType.equals("application/pdf")) {
                return ResponseEntity.badRequest()
                        .body(new AssistantResponse(null, false, "Seuls les fichiers PDF sont acceptés."));
            }

            String pdfText;
            try (PDDocument document = Loader.loadPDF(file.getBytes())) {
                PDFTextStripper stripper = new PDFTextStripper();
                pdfText = stripper.getText(document);
            }

            if (pdfText == null || pdfText.isBlank()) {
                return ResponseEntity.badRequest()
                        .body(new AssistantResponse(null, false, "Le PDF ne contient pas de texte extractible (PDF scanné ?)."));
            }

            if (pdfText.length() > 6000) {
                pdfText = pdfText.substring(0, 6000) + "\n[... texte tronqué ...]";
            }

            AssistantRequest request = new AssistantRequest("resume_pdf", pdfText, role);
            AssistantResponse response = assistantService.process(request);


            if (!response.isSuccess()) {
                return ResponseEntity.status(500).body(response);
            }
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace(); // affiche la vraie erreur dans les logs IntelliJ
            return ResponseEntity.status(500)
                    .body(new AssistantResponse(null, false, "Erreur lors du traitement du PDF : " + e.getMessage()));
        }
    }
}