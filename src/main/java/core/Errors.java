package core;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class Errors extends ResponseEntityExceptionHandler {
    record Failure(int code, String message, Instant timestamp, Map<String, String> errors) {}

    static void unauthorized(HttpServletResponse response, ObjectMapper mapper) throws IOException {
        response.setStatus(401);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        mapper.writeValue(response.getOutputStream(),
            new Failure(401, "Token ausente o inválido", Instant.now(), Map.of()));
    }

    @ExceptionHandler(ApiException.class)
    ResponseEntity<Failure> business(ApiException exception) {
        return failure(exception.status, exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Failure> conflict() {
        return failure(HttpStatus.CONFLICT, "Dato duplicado o referencia en uso");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Failure> unexpected(Exception exception) {
        logger.error("Error interno", exception);
        return failure(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno");
    }

    private ResponseEntity<Failure> failure(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new Failure(status.value(), message, Instant.now(), Map.of()));
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers,
            HttpStatusCode status, org.springframework.web.context.request.WebRequest request) {
        String message = body instanceof ProblemDetail detail ? detail.getDetail() : "Solicitud inválida";
        return new ResponseEntity<>(new Failure(status.value(), message, Instant.now(), Map.of()), headers, status);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, org.springframework.web.context.request.WebRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
            fields.put(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new Failure(400, "Validación fallida", Instant.now(), fields));
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
            HttpHeaders headers, HttpStatusCode status, org.springframework.web.context.request.WebRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(result ->
            fields.put(result.getMethodParameter().getParameterName(),
                result.getResolvableErrors().getFirst().getDefaultMessage()));
        return ResponseEntity.badRequest().body(new Failure(400, "Validación fallida", Instant.now(), fields));
    }
}
