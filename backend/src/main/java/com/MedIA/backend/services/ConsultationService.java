package com.MedIA.backend.services;

import com.MedIA.backend.entities.Consultation;
import com.MedIA.backend.entities.user;
import com.MedIA.backend.repositories.ConsultationRepository;
import com.MedIA.backend.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ConsultationService {

    @Autowired
    private ConsultationRepository consultationRepository;

    @Autowired
    private UserRepository userRepository;

    // Créer ou enregistrer une consultation
    public Consultation creerConsultation(Consultation consultation, String emailUtilisateurConnecte) {
        user utilisateur = userRepository.findByEmail(emailUtilisateurConnecte)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));

        consultation.setUtilisateur(utilisateur);

        return consultationRepository.save(consultation);
    }

    // Récupérer l'historique des consultations d'un patient
    public List<Consultation> obtenirConsultationsParPatient(Long patientId) {
        return consultationRepository.findByPatientId(patientId);
    }

    // Récupérer toutes les consultations
    public List<Consultation> obtenirToutesLesConsultations() {
        return consultationRepository.findAll();
    }

    // Récupérer une consultation par son ID
    public Consultation obtenirConsultationParId(Long id) {
        return consultationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Consultation non trouvée avec l'id : " + id));
    }

    // Modifier une consultation
    public Consultation modifierConsultation(Long id, Consultation details) {
        Consultation consultation = obtenirConsultationParId(id);
        consultation.setConstantesSaisies(details.getConstantesSaisies());
        consultation.setRapportMedecin(details.getRapportMedecin());
        if (details.getPatient() != null) {
            consultation.setPatient(details.getPatient());
        }
        if (details.getUtilisateur() != null) {
            consultation.setUtilisateur(details.getUtilisateur());
        }
        return consultationRepository.save(consultation);
    }

    // Supprimer une consultation
    public void supprimerConsultation(Long id) {
        Consultation consultation = obtenirConsultationParId(id);
        consultationRepository.delete(consultation);
    }
}