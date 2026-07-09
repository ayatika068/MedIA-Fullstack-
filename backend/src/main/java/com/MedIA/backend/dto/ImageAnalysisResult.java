package com.MedIA.backend.dto;

import java.util.List;

public record ImageAnalysisResult(
    String typeImage,
    String modele,
    String prediction,
    Double confiance,
    List<String> observations,
    String recommandation
) {
}
