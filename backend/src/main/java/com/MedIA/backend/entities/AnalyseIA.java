package com.MedIA.backend.entities;

import com.MedIA.backend.enums.TypeAnalyse;
import com.MedIA.backend.enums.TypeImageMedicale;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "analyses_ia")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalyseIA {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_analyse", nullable = false)
    private TypeAnalyse typeAnalyse;

    @Column(name = "donnees_entree", columnDefinition = "TEXT")
    private String donneesEntree;

    /** Type de l'examen pour les analyses d'image (RADIOGRAPHIE, SCANNER ou IRM). */
    @Enumerated(EnumType.STRING)
    @Column(name = "type_image")
    private TypeImageMedicale typeImage;

    @Column(name = "resultat_ia", columnDefinition = "TEXT")
    private String resultatIA;

    @Column(name = "diagnostic_suggere")
    private String diagnosticSuggere;

    @Column(name = "taux_certitude")
    private Double tauxCertitude;

    @Column(name = "date_analyse")
    private LocalDateTime dateAnalyse;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "consultation_id", nullable = false)
    @JsonIgnoreProperties({"analysesIA", "hibernateLazyInitializer", "handler"})
    private Consultation consultation;

    @PrePersist
    protected void onCreate() {
        this.dateAnalyse = LocalDateTime.now();
    }
}
