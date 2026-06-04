package com.docgen.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GenerateRequest {
    @NotBlank(message = "payload must not be blank")
    private String payload;  // Raw JSON string
}
