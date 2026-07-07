package com.MedIA.backend.controllers;

import com.MedIA.backend.entities.Patient;
import com.MedIA.backend.services.PatientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/patients")
@CrossOrigin(originPatterns = "*")
public class PatientController {

    @Autowired
    private PatientService patientService;

    // Endpoint pour le bouton "+ Nouveau patient"
    @PostMapping("/creer")
    public ResponseEntity<Patient> creerPatient(@RequestBody Patient patient) {
        Patient nouveauPatient = patientService.enregistrerPatient(patient);
        return ResponseEntity.ok(nouveauPatient);
    }

    // Endpoint pour lister tes patients
    @GetMapping("/liste")
    public ResponseEntity<List<Patient>> listerPatients() {
        return ResponseEntity.ok(patientService.récupérerTousLesPatients());
    }

    // Endpoint pour récupérer un patient par son ID
    @GetMapping("/{id}")
    public ResponseEntity<Patient> obtenirPatientParId(@PathVariable Long id) {
        return ResponseEntity.ok(patientService.obtenirPatientParId(id));
    }

    // Endpoint pour modifier un patient
    @PutMapping("/modifier/{id}")
    public ResponseEntity<Patient> modifierPatient(@PathVariable Long id, @RequestBody Patient patient) {
        return ResponseEntity.ok(patientService.modifierPatient(id, patient));
    }

    // Endpoint pour supprimer un patient
    @DeleteMapping("/supprimer/{id}")
    public ResponseEntity<Void> supprimerPatient(@PathVariable Long id) {
        patientService.supprimerPatient(id);
        return ResponseEntity.ok().build();
    }
}