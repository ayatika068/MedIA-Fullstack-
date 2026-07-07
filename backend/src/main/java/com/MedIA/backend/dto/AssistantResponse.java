package com.MedIA.backend.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssistantResponse {
    private String result;
    private boolean success;
    private String error;
}
