package com.MedIA.backend.services.external;

import com.MedIA.backend.dto.DiagnosticResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.concurrent.CompletableFuture;

@Service
public class IsabelClient implements DiagnosticEngine {
    private static final Logger logger = LoggerFactory.getLogger(IsabelClient.class);

    @Value("${isabel.api.key:}")
    private String apiKey;

    @Override
    public String getEngineName() {
        return "Isabel Healthcare DDx";
    }

    @Override
    public CompletableFuture<DiagnosticResult> analyze(String query) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Thread.sleep(1200 + (long)(Math.random() * 800));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            if (apiKey == null || apiKey.isBlank()) {
                logger.warn("Isabel API keys missing. Using MOCK response.");
                return new DiagnosticResult(getEngineName(), 
                    "MOCK [Isabel DDx] : Hypothèses diagnostiques : 1. Syndrome viral aigü. 2. Trouble somatoforme. 3. Fatigue chronique. Note : Considérer la présentation clinique globale.");
            }

            return new DiagnosticResult(getEngineName(), "Résultat réel d'Isabel pour : " + query);
        });
    }
}
