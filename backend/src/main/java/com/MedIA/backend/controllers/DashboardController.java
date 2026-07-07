package com.MedIA.backend.controllers;

import com.MedIA.backend.dto.DashboardStatsDTO;
import com.MedIA.backend.services.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@CrossOrigin(originPatterns = "*")
public class DashboardController {

    @Autowired
    private DashboardService dashboardService;

    @GetMapping("/stats")
    public ResponseEntity<DashboardStatsDTO> getDashboardStats() {
        return ResponseEntity.ok(dashboardService.getStats());
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getDashboardSummary(@org.springframework.web.bind.annotation.RequestParam(required = false, defaultValue = "MEDECIN") String role) {
        Map<String, Object> summary = dashboardService.getDashboardSummary(role);
        return ResponseEntity.ok(summary);
    }
} // Une seule accolade finale pour fermer la classe !