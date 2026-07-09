package com.MedIA.backend.dto;

public class DiagnosticResult {
    private String engineName;
    private String rawDiagnosis;

    public DiagnosticResult() {}

    public DiagnosticResult(String engineName, String rawDiagnosis) {
        this.engineName = engineName;
        this.rawDiagnosis = rawDiagnosis;
    }

    public String getEngineName() { return engineName; }
    public void setEngineName(String engineName) { this.engineName = engineName; }

    public String getRawDiagnosis() { return rawDiagnosis; }
    public void setRawDiagnosis(String rawDiagnosis) { this.rawDiagnosis = rawDiagnosis; }
}
