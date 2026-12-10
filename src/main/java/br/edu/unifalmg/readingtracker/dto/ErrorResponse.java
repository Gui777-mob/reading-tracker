package br.edu.unifalmg.readingtracker.dto;

import java.util.List;

public record ErrorResponse(
        int status,
        String message,
        List<FieldErrorDto> errors
) {
    public static ErrorResponse of(int status, String message) {
        return new ErrorResponse(status, message, List.of());
    }

    public static ErrorResponse validation(List<FieldErrorDto> errors) {
        return new ErrorResponse(400, "Validation failed", List.copyOf(errors));
    }
}
