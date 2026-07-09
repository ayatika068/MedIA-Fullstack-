package com.MedIA.backend.dto;

public class DiagnosticRequest {
    private String query;

    public DiagnosticRequest() {
    }

    public DiagnosticRequest(String query) {
        this.query = query;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }
}
