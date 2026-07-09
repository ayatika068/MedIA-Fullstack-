package com.MedIA.backend.services.external;

import com.MedIA.backend.dto.DiagnosticResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.concurrent.CompletableFuture;

@Service
public class InfermedicaClient implements DiagnosticEngine {
    private static final Logger logger = LoggerFactory.getLogger(InfermedicaClient.class);

    @Value("${infermedica.app.id:}")
    private String appId;
    
    @Value("${infermedica.app.key:}")
    private String appKey;

    @Override
    public String getEngineName() {
        return "Infermedica API";
    }

    @Override
    public CompletableFuture<DiagnosticResult> analyze(String query) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Simulation d'un délai réseau de 1 à 2 secondes
                Thread.sleep(1000 + (long)(Math.random() * 1000));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            if (appId == null || appId.isBlank() || appKey == null || appKey.isBlank()) {
                logger.warn("Infermedica API keys missing. Using MOCK response.");
                return new DiagnosticResult(getEngineName(), 
                    "MOCK [Infermedica] : Le triage suggère une consultation non urgente. Conditions probables liées aux symptômes décrits : Céphalée de tension (65%), Migraine (25%). Recommandation : Repos, hydratation, paracétamol.");
            }

            // TODO: Implémenter l'appel réel RestTemplate ou WebClient vers api.infermedica.com/v3/diagnosis
            return new DiagnosticResult(getEngineName(), "Résultat réel d'Infermedica pour : " + query);
        });
    }
}
