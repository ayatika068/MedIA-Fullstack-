package com.MedIA.backend.services.external;

import com.MedIA.backend.dto.DiagnosticResult;
import java.util.concurrent.CompletableFuture;

public interface DiagnosticEngine {
    String getEngineName();
    CompletableFuture<DiagnosticResult> analyze(String query);
}
