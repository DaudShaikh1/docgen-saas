package com.docgen.exception;

import com.docgen.dto.ValidationError;
import lombok.Getter;

import java.util.List;

@Getter
public class TemplateValidationException extends RuntimeException {
    private final List<ValidationError> errors;

    public TemplateValidationException(List<ValidationError> errors) {
        super("Template validation failed");
        this.errors = errors;
    }
}
