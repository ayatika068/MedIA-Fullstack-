package com.MedIA.backend.services.external;

import com.MedIA.backend.dto.DiagnosticResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.concurrent.CompletableFuture;

@Service
public class AdaClient implements DiagnosticEngine {
    private static final Logger logger = LoggerFactory.getLogger(AdaClient.class);

    @Value("${ada.api.key:}")
    private String apiKey;

    @Override
    public String getEngineName() {
        return "Ada Health";
    }

    @Override
    public CompletableFuture<DiagnosticResult> analyze(String query) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Thread.sleep(800 + (long)(Math.random() * 1000));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            if (apiKey == null || apiKey.isBlank()) {
                logger.warn("Ada Health API keys missing. Using MOCK response.");
                return new DiagnosticResult(getEngineName(), 
                    "MOCK [Ada Health] : Évaluation des symptômes : Les symptômes décrits pourraient indiquer une affection bénigne auto-résolutive. Signes d'alerte sévères absents. Orientation suggérée : Auto-soins et surveillance.");
            }

            return new DiagnosticResult(getEngineName(), "Résultat réel d'Ada Health pour : " + query);
        });
    }
}
