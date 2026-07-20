package com.MedIA.backend.repositories;

import com.MedIA.backend.entities.AnalyseIA;
import com.MedIA.backend.enums.TypeAnalyse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AnalyseIARepository extends JpaRepository<AnalyseIA, Long> {
    // Permet de filtrer les analyses par type (IMAGE, PREDICTION, RESUME)
    List<AnalyseIA> findByTypeAnalyse(TypeAnalyse typeAnalyse);

    long countByTypeAnalyse(TypeAnalyse typeAnalyse);

    @org.springframework.data.jpa.repository.Query("SELECT AVG(a.tauxCertitude) FROM AnalyseIA a WHERE a.tauxCertitude IS NOT NULL")
    Double getAverageTauxCertitude();
}