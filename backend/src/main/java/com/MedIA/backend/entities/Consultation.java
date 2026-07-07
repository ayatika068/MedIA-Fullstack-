package com.MedIA.backend.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "consultations")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Consultation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime date;

    @Column(columnDefinition = "TEXT")
    private String constantesSaisies;

    @Column(columnDefinition = "TEXT")
    private String rapportMedecin;

    // Relation 1 : Liaison avec le Patient
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id", nullable = false)
    @JsonIgnoreProperties({"consultations", "hibernateLazyInitializer", "handler"})
    private Patient patient;

    // Relation 2 : Liaison avec ton entité 'user'
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private user utilisateur;

    // Relation 3 : Liaison avec les Analyses IA (maître de la relation mappedBy)
    @OneToMany(mappedBy = "consultation", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<AnalyseIA> analysesIA;

    @PrePersist
    protected void onCreate() {
        this.date = LocalDateTime.now();
    }
}