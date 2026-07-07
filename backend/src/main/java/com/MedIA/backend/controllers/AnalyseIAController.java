package com.MedIA.backend.controllers;

import com.MedIA.backend.entities.AnalyseIA;
import com.MedIA.backend.services.AnalyseIAService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ia")
@CrossOrigin(originPatterns = "*")
public class AnalyseIAController {

    @Autowired
    private AnalyseIAService iaService;

    // Endpoint pour envoyer une demande à l'assistant médical IA
    @PostMapping("/analyser-texte")
    public ResponseEntity<AnalyseIA> analyserSymptomes(@RequestBody AnalyseIA requeteAnalyse) {
        // Pour l'instant, on simule la structure de réponse de l'IA
        requeteAnalyse.setResultatIA("Compte tenu du profil et de la symptomatologie, je recommande : ECG 12 dérivations en priorité");
        requeteAnalyse.setTauxCertitude(96.4);

        AnalyseIA reponseSauvegardee = iaService.enregistrerAnalyse(requeteAnalyse);
        return ResponseEntity.ok(reponseSauvegardee);
    }
}