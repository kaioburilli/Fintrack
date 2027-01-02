package dev.fintrack.validation;

import java.util.List;

public class RequestValidationException extends RuntimeException {
    private final List<FieldError> errors;

    public RequestValidationException(List<FieldError> errors) {
        super("Corrija os campos indicados e tente novamente.");
        this.errors = List.copyOf(errors);
    }

    public List<FieldError> getErrors() {
        return errors;
    }
}
