package com.MedIA.backend.controllers;

import com.MedIA.backend.dto.DiagnosticRequest;
import com.MedIA.backend.dto.DiagnosticResponse;
import com.MedIA.backend.services.DiagnosticService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/diagnostic")
@CrossOrigin(originPatterns = "*")
public class DiagnosticController {
    private final DiagnosticService diagnosticService;

    public DiagnosticController(DiagnosticService diagnosticService) {
        this.diagnosticService = diagnosticService;
    }

    @GetMapping("/engines")
    public ResponseEntity<List<String>> getAvailableEngines() {
        return ResponseEntity.ok(diagnosticService.getAvailableEngines());
    }

    @PostMapping("/analyze")
    public ResponseEntity<DiagnosticResponse> analyzeWithAllEngines(@RequestBody DiagnosticRequest request) {
        return ResponseEntity.ok(diagnosticService.analyzeWithAllEngines(request.getQuery()));
    }

    @PostMapping("/analyze/{engine}")
    public ResponseEntity<DiagnosticResponse> analyzeWithEngine(
            @PathVariable String engine,
            @RequestBody DiagnosticRequest request
    ) {
        return ResponseEntity.ok(diagnosticService.analyzeWithEngine(engine, request.getQuery()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
    }
}
