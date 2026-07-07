package com.MedIA.backend.controllers;

import com.MedIA.backend.entities.Consultation;
import com.MedIA.backend.services.ConsultationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/consultations")
@CrossOrigin(originPatterns = "*")
public class ConsultationController {

    @Autowired
    private ConsultationService consultationService;

    // Endpoint pour enregistrer une nouvelle consultation
    @PostMapping("/creer")
    public ResponseEntity<Consultation> ajouterConsultation(@RequestBody Consultation consultation) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName(); // email extrait du token JWT

        Consultation nouvelleConsultation = consultationService.creerConsultation(consultation, email);
        return ResponseEntity.ok(nouvelleConsultation);
    }

    // Endpoint pour voir l'historique d'un patient spécifique
    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<Consultation>> getHistoriquePatient(@PathVariable Long patientId) {
        List<Consultation> historique = consultationService.obtenirConsultationsParPatient(patientId);
        return ResponseEntity.ok(historique);
    }

    // Endpoint pour récupérer toutes les consultations
    @GetMapping("/liste")
    public ResponseEntity<List<Consultation>> listerConsultations() {
        return ResponseEntity.ok(consultationService.obtenirToutesLesConsultations());
    }

    // Endpoint pour récupérer une consultation par son ID
    @GetMapping("/{id}")
    public ResponseEntity<Consultation> obtenirConsultationParId(@PathVariable Long id) {
        return ResponseEntity.ok(consultationService.obtenirConsultationParId(id));
    }

    // Endpoint pour modifier une consultation
    @PutMapping("/modifier/{id}")
    public ResponseEntity<Consultation> modifierConsultation(@PathVariable Long id, @RequestBody Consultation consultation) {
        return ResponseEntity.ok(consultationService.modifierConsultation(id, consultation));
    }

    // Endpoint pour supprimer une consultation
    @DeleteMapping("/supprimer/{id}")
    public ResponseEntity<Void> supprimerConsultation(@PathVariable Long id) {
        consultationService.supprimerConsultation(id);
        return ResponseEntity.ok().build();
    }
}