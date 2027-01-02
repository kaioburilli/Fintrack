package dev.fintrack.web;

import dev.fintrack.validation.InvalidRequestException;
import dev.fintrack.validation.RequestValidationException;

import dev.fintrack.validation.FieldError;

import java.sql.SQLException;
import java.util.List;
import dev.fintrack.entries.EntryEditException;
import jakarta.persistence.OptimisticLockException;
import org.springframework.dao.OptimisticLockingFailureException;

import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiErrorHandler extends ResponseEntityExceptionHandler {
    @ExceptionHandler(EntryEditException.class)
    ResponseEntity<Object> editFailure(EntryEditException exception, WebRequest request) {
        return editProblem(exception.status(), request);
    }

    private ResponseEntity<Object> editProblem(int status, WebRequest request) {
        return switch (status) {
            case 404 -> problem(404, "record-not-found", "RECORD_NOT_FOUND", "Lançamento não encontrado",
                    "O lançamento solicitado não foi encontrado.", List.of(), request);
            case 428 -> problem(428, "version-required", "VERSION_REQUIRED", "Versão obrigatória",
                    "Consulte o lançamento e envie o ETag recebido no cabeçalho If-Match.", List.of(), request);
            default -> problem(412, "version-conflict", "VERSION_CONFLICT", "Lançamento alterado",
                    "O lançamento foi alterado por outro cliente. Carregue a versão atual antes de salvar novamente.",
                    List.of(), request);
        };
    }

    @ExceptionHandler(InvalidRequestException.class)
    ResponseEntity<Object> invalidRequest(WebRequest request) {
        return requestProblem(400, request);
    }

    @ExceptionHandler(RequestValidationException.class)
    ResponseEntity<Object> invalidData(RequestValidationException exception, WebRequest request) {
        return problem(422, "validation-error", "VALIDATION_ERROR", "Dados inválidos",
                "Corrija os campos indicados e tente novamente.", exception.getErrors(), request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return switch (status.value()) {
            case 400, 406, 415 -> requestProblem(status.value(), request);
            default -> super.handleExceptionInternal(exception, body, headers, status, request);
        };
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> serviceFailure(Exception exception, WebRequest request) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof OptimisticLockException || cause instanceof OptimisticLockingFailureException) {
                return editProblem(412, request);
            }
        }
        if (isStorageUnavailable(exception)) {
            return problem(503, "service-unavailable", "SERVICE_UNAVAILABLE", "Serviço indisponível",
                    "O serviço está temporariamente indisponível.", List.of(), request);
        }
        logger.error("Falha ao processar operação financeira: " + exception.getClass().getSimpleName());
        return problem(500, "internal-error", "INTERNAL_ERROR", "Falha interna",
                "Não foi possível concluir a operação.", List.of(), request);
    }

    private boolean isStorageUnavailable(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof CannotCreateTransactionException
                    || cause instanceof DataAccessResourceFailureException
                    || cause instanceof TransientDataAccessResourceException) {
                return true;
            }
            if (cause instanceof SQLException sqlException) {
                String state = sqlException.getSQLState();
                if (state != null && (state.startsWith("08")
                        || List.of("57P01", "57P02", "57P03").contains(state))) {
                    return true;
                }
            }
        }
        return false;
    }

    private ResponseEntity<Object> requestProblem(int status, WebRequest request) {
        return switch (status) {
            case 406 -> problem(406, "not-acceptable", "NOT_ACCEPTABLE", "Representação não aceita",
                    "A operação responde em JSON; ajuste o cabeçalho Accept.", List.of(), request);
            case 415 -> problem(415, "unsupported-media-type", "UNSUPPORTED_MEDIA_TYPE",
                    "Tipo de conteúdo não suportado", "Envie o corpo com Content-Type application/json.", List.of(), request);
            default -> problem(400, "invalid-request", "INVALID_REQUEST", "Requisição inválida",
                    "A estrutura da requisição não corresponde ao contrato da operação.", List.of(), request);
        };
    }

    private ResponseEntity<Object> problem(int status, String type, String code, String title,
            String detail, List<FieldError> errors, WebRequest request) {
        String instance = request instanceof ServletWebRequest servletRequest
                ? servletRequest.getRequest().getServletPath() : "/api/v1/expenses";
        ApiProblem body = new ApiProblem("urn:fintrack:problem:" + type, title, status,
                detail, instance, code, errors);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .cacheControl(CacheControl.noStore()).body(body);
    }
}
