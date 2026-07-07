package com.MedIA.backend.repositories;

import com.MedIA.backend.entities.Consultation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ConsultationRepository extends JpaRepository<Consultation, Long> {
    // Récupérer toutes les consultations d'un patient spécifique
    List<Consultation> findByPatientId(Long patientId);

    // Requête explicite : trie par date descendante et limite aux 5 premiers
    @Query(value = "SELECT c FROM Consultation c ORDER BY c.date DESC LIMIT 5")
    List<Consultation> findTop5Recent();
}