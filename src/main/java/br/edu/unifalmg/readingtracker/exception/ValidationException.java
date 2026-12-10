package br.edu.unifalmg.readingtracker.exception;

import br.edu.unifalmg.readingtracker.dto.FieldErrorDto;

import java.util.List;

public class ValidationException extends RuntimeException {

    private final List<FieldErrorDto> errors;

    public ValidationException(List<FieldErrorDto> errors) {
        super("Validation failed");
        this.errors = List.copyOf(errors);
    }

    public ValidationException(String field, String message) {
        this(List.of(new FieldErrorDto(field, message)));
    }

    public List<FieldErrorDto> getErrors() {
        return errors;
    }
}
