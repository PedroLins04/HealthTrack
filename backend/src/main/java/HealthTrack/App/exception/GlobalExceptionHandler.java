package HealthTrack.App.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handles a missing entity (e.g. user or profile not found by id).
     * Responds with 404 Not Found.
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "Resource not found", ex.getMessage());
    }

    /**
     * Handles business conflicts: duplicate email or a profile that already exists.
     * Both are translated to 409 Conflict.
     */
    @ExceptionHandler({EmailAlreadyExistsException.class, ProfileAlreadyExistsException.class})
    public ProblemDetail handleConflict(RuntimeException ex) {
        return build(HttpStatus.CONFLICT, "Conflict", ex.getMessage());
    }

    /**
     * Handles Bean Validation failures on the request body (@Valid).
     * Responds with 400 Bad Request and an "errors" map (field -> message),
     * so the client knows exactly which fields are invalid.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> errors.putIfAbsent(e.getField(),
                        e.getDefaultMessage() != null ? e.getDefaultMessage() : "Invalid value"));

        ProblemDetail problem = build(HttpStatus.BAD_REQUEST, "Validation failed",
                "One or more fields are invalid");
        problem.setProperty("errors", errors);
        return problem;
    }

    /**
     * Handles a request body that cannot be parsed: malformed JSON, missing body,
     * invalid date format or an enum value that does not exist (e.g. sex = "XYZ").
     * Responds with 400 Bad Request.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadable(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, "Malformed request",
                "Request body is missing, malformed or contains an invalid value");
    }

    /**
     * Handles a path/query parameter with the wrong type, such as an invalid UUID.
     * Responds with 400 Bad Request and names the offending parameter.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST, "Invalid parameter",
                "Parameter '" + ex.getName() + "' has an invalid value");
    }

    /**
     * Safety net for any exception not handled above.
     * Logs the full stack trace on the server, but returns only a generic message
     * with 500 Internal Server Error, so internal details never reach the client.
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error",
                "An unexpected error occurred");
    }

    /**
     * Builds the standard error response used by every handler:
     * HTTP status, short title, detail and a timestamp.
     */
    private ProblemDetail build(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }
}