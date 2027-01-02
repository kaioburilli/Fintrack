package dev.fintrack.web;

import dev.fintrack.validation.FieldError;

import java.util.List;

public record ApiProblem(String type, String title, int status, String detail,
        String instance, String code, List<FieldError> errors) {
    public ApiProblem {
        errors = List.copyOf(errors);
    }
}
