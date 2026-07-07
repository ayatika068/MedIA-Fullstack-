package com.MedIA.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsDTO {
    private long totalPatients;
    private long totalImagesTraitees;
    private long totalAlertesActives;
    private double precisionIA;
}
