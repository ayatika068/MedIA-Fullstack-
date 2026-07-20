package com.MedIA.backend.controllers;

import com.MedIA.backend.entities.RendezVous;
import com.MedIA.backend.repositories.RendezVousRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rendezvous")
@CrossOrigin("*") // Permettre l'accès depuis le frontend (CORS)
public class RendezVousController {

    @Autowired
    private RendezVousRepository rendezVousRepository;

    @GetMapping("/liste")
    public List<RendezVous> getAllRendezVous() {
        return rendezVousRepository.findAll();
    }

    @PostMapping("/ajouter")
    public ResponseEntity<RendezVous> ajouterRendezVous(@RequestBody RendezVous rv) {
        RendezVous saved = rendezVousRepository.save(rv);
        return ResponseEntity.ok(saved);
    }
}
