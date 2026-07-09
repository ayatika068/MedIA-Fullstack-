package com.MedIA.backend.services;

import com.MedIA.backend.dto.DiagnosticResponse;
import com.MedIA.backend.dto.DiagnosticResult;
import com.MedIA.backend.services.external.DiagnosticEngine;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

@Service
public class DiagnosticService {
    private final List<DiagnosticEngine> engines;

    public DiagnosticService(List<DiagnosticEngine> engines) {
        this.engines = engines;
    }

    public List<String> getAvailableEngines() {
        return engines.stream()
                .map(DiagnosticEngine::getEngineName)
                .toList();
    }

    public DiagnosticResponse analyzeWithAllEngines(String query) {
        String cleanQuery = validateQuery(query);
        List<CompletableFuture<DiagnosticResult>> futures = engines.stream()
                .map(engine -> engine.analyze(cleanQuery))
                .toList();

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        List<DiagnosticResult> results = futures.stream()
                .map(CompletableFuture::join)
                .toList();

        return new DiagnosticResponse(cleanQuery, results);
    }

    public DiagnosticResponse analyzeWithEngine(String engineKey, String query) {
        String cleanQuery = validateQuery(query);
        DiagnosticEngine engine = findEngine(engineKey);
        DiagnosticResult result = engine.analyze(cleanQuery).join();
        return new DiagnosticResponse(cleanQuery, List.of(result));
    }

    private DiagnosticEngine findEngine(String engineKey) {
        String normalizedKey = normalize(engineKey);

        return engines.stream()
                .filter(engine -> matches(engine, normalizedKey))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Moteur diagnostic inconnu: " + engineKey));
    }

    private boolean matches(DiagnosticEngine engine, String normalizedKey) {
        String normalizedName = normalize(engine.getEngineName());
        String normalizedClassName = normalize(engine.getClass().getSimpleName().replace("Client", ""));
        return normalizedName.contains(normalizedKey) || normalizedClassName.equals(normalizedKey);
    }

    private String validateQuery(String query) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Le champ 'query' est obligatoire.");
        }
        return query.trim();
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
