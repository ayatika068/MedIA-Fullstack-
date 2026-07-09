package com.MedIA.backend.dto;

import java.util.List;

public class DiagnosticResponse {
    private String query;
    private List<DiagnosticResult> results;

    public DiagnosticResponse() {
    }

    public DiagnosticResponse(String query, List<DiagnosticResult> results) {
        this.query = query;
        this.results = results;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public List<DiagnosticResult> getResults() {
        return results;
    }

    public void setResults(List<DiagnosticResult> results) {
        this.results = results;
    }
}
