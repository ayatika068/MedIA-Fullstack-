package com.MedIA.backend.entities;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "password_reset_tokens")
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String token;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private user utilisateur;

    @Column(nullable = false)
    private LocalDateTime dateExpiration;

    public PasswordResetToken() {}

    public PasswordResetToken(String token, user utilisateur, LocalDateTime dateExpiration) {
        this.token = token;
        this.utilisateur = utilisateur;
        this.dateExpiration = dateExpiration;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public user getUtilisateur() { return utilisateur; }
    public void setUtilisateur(user utilisateur) { this.utilisateur = utilisateur; }
    public LocalDateTime getDateExpiration() { return dateExpiration; }
    public void setDateExpiration(LocalDateTime dateExpiration) { this.dateExpiration = dateExpiration; }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(dateExpiration);
    }
}