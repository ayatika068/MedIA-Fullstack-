package com.MedIA.backend.services;

import com.MedIA.backend.entities.Patient;
import com.MedIA.backend.repositories.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class PatientService {

    @Autowired
    private PatientRepository patientRepository;

    // Enregistrer un nouveau patient en base
    public Patient enregistrerPatient(Patient patient) {
        return patientRepository.save(patient);
    }

    // Récupérer tous les patients (utile pour les listes)
    public List<Patient> récupérerTousLesPatients() {
        return patientRepository.findAll();
    }

    // Récupérer un patient par son ID
    public Patient obtenirPatientParId(Long id) {
        return patientRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Patient non trouvé avec l'id : " + id));
    }

    // Modifier un patient existant
    public Patient modifierPatient(Long id, Patient patientDetails) {
        Patient patient = obtenirPatientParId(id);
        patient.setNom(patientDetails.getNom());
        patient.setPrenom(patientDetails.getPrenom());
        patient.setDateNaissance(patientDetails.getDateNaissance());
        patient.setGenre(patientDetails.getGenre());
        patient.setTelephone(patientDetails.getTelephone());
        patient.setEmail(patientDetails.getEmail());
        patient.setAdresse(patientDetails.getAdresse());
        patient.setVille(patientDetails.getVille());
        patient.setCodePostal(patientDetails.getCodePostal());
        return patientRepository.save(patient);
    }

    // Supprimer un patient
    public void supprimerPatient(Long id) {
        Patient patient = obtenirPatientParId(id);
        patientRepository.delete(patient);
    }
}