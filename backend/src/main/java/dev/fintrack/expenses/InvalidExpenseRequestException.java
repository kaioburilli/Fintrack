package dev.fintrack.expenses;

public class InvalidExpenseRequestException extends RuntimeException {
    public InvalidExpenseRequestException() {
        super("A estrutura da requisição não corresponde ao contrato da operação.");
    }
}
