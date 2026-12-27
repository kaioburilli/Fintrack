package dev.fintrack.incomes;

import dev.fintrack.expenses.InvalidExpenseRequestException;

import java.util.Set;

import com.fasterxml.jackson.annotation.JsonCreator;
import tools.jackson.databind.JsonNode;

public record CreateIncomeRequest(String description, String category, String amount, String receivedDate) {
    private static final Set<String> FIELDS = Set.of("description", "category", "amount", "receivedDate");

    public CreateIncomeRequest {
        if (description == null || category == null || amount == null || receivedDate == null) {
            throw new InvalidExpenseRequestException();
        }
    }

    // Validate the JSON shape before binding strings: Jackson's scalar coercion
    // must not turn a JSON number or boolean into a valid income field.
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CreateIncomeRequest fromJson(JsonNode json) {
        if (json == null || !json.isObject() || json.size() != FIELDS.size()
                || FIELDS.stream().anyMatch(field -> !json.path(field).isString())) {
            throw new InvalidExpenseRequestException();
        }
        return new CreateIncomeRequest(json.get("description").stringValue(),
                json.get("category").stringValue(), json.get("amount").stringValue(),
                json.get("receivedDate").stringValue());
    }
}
