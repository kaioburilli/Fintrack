package dev.fintrack.validation;

public class InvalidRequestException extends RuntimeException {
    public InvalidRequestException() {
        super("A estrutura da requisição não corresponde ao contrato da operação.");
    }
}
