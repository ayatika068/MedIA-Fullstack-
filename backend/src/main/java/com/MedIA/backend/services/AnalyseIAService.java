package com.MedIA.backend.services;

import com.MedIA.backend.entities.AnalyseIA;
import com.MedIA.backend.enums.TypeAnalyse;
import com.MedIA.backend.repositories.AnalyseIARepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class AnalyseIAService {

    @Autowired
    private AnalyseIARepository analyseIARepository;

    // Sauvegarder une analyse générée par l'IA dans l'historique
    public AnalyseIA enregistrerAnalyse(AnalyseIA analyse) {
        return analyseIARepository.save(analyse);
    }

    // Récupérer les analyses de type TEXTE / ASSISTANT
    public List<AnalyseIA> obtenirAnalysesParType(TypeAnalyse type) {
        return analyseIARepository.findByTypeAnalyse(type);
    }
}