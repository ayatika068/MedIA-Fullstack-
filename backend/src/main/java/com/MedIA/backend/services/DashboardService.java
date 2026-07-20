package com.MedIA.backend.services;

import com.MedIA.backend.dto.DashboardStatsDTO;
import com.MedIA.backend.entities.Consultation;
import com.MedIA.backend.repositories.AnalyseIARepository;
import com.MedIA.backend.repositories.ConsultationRepository;
import com.MedIA.backend.repositories.PatientRepository;
import com.MedIA.backend.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private AnalyseIARepository analyseIARepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ConsultationRepository consultationRepository;

    public DashboardStatsDTO getStats() {
        long totalPatients = patientRepository.count();
        long totalImages = analyseIARepository.countByTypeAnalyse(com.MedIA.backend.enums.TypeAnalyse.IMAGE);
        long alertesActives = 0;
        
        Double avgPrecision = analyseIARepository.getAverageTauxCertitude();
        double precisionIA = (avgPrecision != null) ? avgPrecision : 0.0;

        return new DashboardStatsDTO(totalPatients, totalImages, alertesActives, precisionIA);
    }

    // 2. L'AUTRE MÉTHODE : Pour l'endpoint global "/summary" avec gestion des rôles
    public Map<String, Object> getDashboardSummary(String role) {
        Map<String, Object> response = new HashMap<>();

        if ("ADMIN".equalsIgnoreCase(role)) {
            response.put("systemStatus", "Actif");
            response.put("totalUsers", userRepository.count());

            File root = new File("/");
            long usableSpace = root.getUsableSpace();
            long totalSpace = root.getTotalSpace();
            int usedPercent = (int) (((totalSpace - usableSpace) * 100) / totalSpace);
            response.put("storageSpace", usedPercent + "%");

            // Logs système factices basés sur les consultations (car pas de table logs)
            List<Consultation> consultationsRecentes = consultationRepository.findTop5Recent();
            List<Map<String, Object>> logsDto = consultationsRecentes.stream().map(c -> {
                Map<String, Object> item = new HashMap<>();
                item.put("type", "CONSULTATION");
                item.put("message", "Nouvelle consultation créée");
                item.put("date", c.getDate());
                return item;
            }).collect(Collectors.toList());
            response.put("logs", logsDto);

        } else if ("INFIRMIER".equalsIgnoreCase(role)) {
            long totalPatients = patientRepository.count();
            response.put("patientsDuJour", totalPatients); // Utilise tous les patients pour l'instant
            response.put("tachesAttente", 0); // Pas de table de tâches pour l'instant

            // Liste vide de soins car pas de table
            response.put("soins", new java.util.ArrayList<>());
            
        } else {
            // MEDECIN (par défaut)
            DashboardStatsDTO stats = this.getStats();
            response.put("stats", stats);

            List<Consultation> consultationsRecentes = consultationRepository.findTop5Recent();

            List<Map<String, Object>> activitesDto = consultationsRecentes.stream().map(c -> {
                Map<String, Object> item = new HashMap<>();
                item.put("id", c.getId());
                item.put("dateCreation", c.getDate());

                if (c.getPatient() != null) {
                    item.put("patientNom", c.getPatient().getNom());
                    item.put("patientPrenom", c.getPatient().getPrenom());
                } else {
                    item.put("patientNom", "Inconnu");
                    item.put("patientPrenom", "");
                }
                return item;
            }).collect(Collectors.toList());

            response.put("activites", activitesDto);
        }

        return response;
    }
}