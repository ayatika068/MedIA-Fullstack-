package com.MedIA.backend.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssistantRequest {
    private String mode;      // "question", "compte_rendu", "analyse", "ordonnance", "lettre"
    private String message;   // texte saisi par l'utilisateur
    private String role;      // ADMIN, MEDECIN, INFIRMIER
}
