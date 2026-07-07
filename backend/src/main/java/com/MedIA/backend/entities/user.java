package com.MedIA.backend.entities;

import com.MedIA.backend.enums.Role;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Table(name = "utilisateurs")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class user {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false)
    private boolean enabled = false;

    // Champ spécifique au rôle MEDECIN
    @Column(name = "specialite")
    private String specialite;

    // Numéro RPPS (identifiant professionnel médecin)
    @Column(name = "rpps")
    private String rpps;

    // Champ commun MEDECIN & INFIRMIER
    @Column(name = "service")
    private String service;

    // Un utilisateur peut effectuer 0..* consultations
    @OneToMany(mappedBy = "utilisateur", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Consultation> consultations;
}