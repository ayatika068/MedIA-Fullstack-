package com.MedIA.backend.dto;

import lombok.Data;
import com.MedIA.backend.enums.Role;

@Data
public class RegisterRequest {
    private String username;
    private String email;
    private String password;
    private Role role;

    // Champs spécifiques au rôle MEDECIN
    private String specialite;
    private String rpps;

    // Champs communs (MEDECIN & INFIRMIER)
    private String service;
}
