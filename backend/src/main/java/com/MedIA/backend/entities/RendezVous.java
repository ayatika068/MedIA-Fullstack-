package com.MedIA.backend.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Entity
@Table(name = "rendez_vous")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RendezVous {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nomPatient;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String statut; // ex: "MAINT.", "AUJOURD'HUI"

    @Column(nullable = false)
    private String heure; // ex: "09:30"
    
    @Column
    private LocalDate dateJour; // Pour filtrer par jour (optionnel mais recommandé)
}
