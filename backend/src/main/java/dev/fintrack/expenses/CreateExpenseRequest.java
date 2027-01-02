package dev.fintrack.expenses;

import dev.fintrack.validation.InvalidRequestException;

import java.util.Set;

import com.fasterxml.jackson.annotation.JsonCreator;
import tools.jackson.databind.JsonNode;

public record CreateExpenseRequest(String description, String category, String amount, String expenseDate) {
    private static final Set<String> FIELDS = Set.of("description", "category", "amount", "expenseDate");

    public CreateExpenseRequest {
        if (description == null || category == null || amount == null || expenseDate == null) {
            throw new InvalidRequestException();
        }
    }

    // Validate the JSON shape before binding strings: Jackson's scalar coercion
    // must not turn a JSON number or boolean into a valid expense field.
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CreateExpenseRequest fromJson(JsonNode json) {
        if (json == null || !json.isObject() || json.size() != FIELDS.size()
                || FIELDS.stream().anyMatch(field -> !json.path(field).isString())) {
            throw new InvalidRequestException();
        }
        return new CreateExpenseRequest(json.get("description").stringValue(),
                json.get("category").stringValue(), json.get("amount").stringValue(),
                json.get("expenseDate").stringValue());
    }
}
