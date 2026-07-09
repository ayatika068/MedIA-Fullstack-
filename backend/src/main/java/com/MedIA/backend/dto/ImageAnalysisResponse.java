package com.MedIA.backend.dto;

import com.MedIA.backend.entities.AnalyseIA;

public record ImageAnalysisResponse(
    AnalyseIA analyse,
    ImageAnalysisResult resultat
) {
}
