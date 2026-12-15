package edu.university.uemssrs.exception;

import edu.university.uemssrs.dto.response.ApiErrorResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Centralized JSON error handler for REST API controllers.
 */
@RestControllerAdvice(basePackages = "edu.university.uemssrs.controller.api")
public class ApiExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationErrors(
            MethodArgumentNotValidException exception) {

        Map<String, String> fieldErrors = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        error -> error.getDefaultMessage() == null
                                ? "Invalid value."
                                : error.getDefaultMessage(),
                        (first, second) -> first,
                        LinkedHashMap::new
                ));

        logger.warn("API request validation failed: {}", fieldErrors);

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Validation failed.",
                fieldErrors
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidRequestBody(
            HttpMessageNotReadableException exception) {

        logger.warn("Malformed API request body: {}", exception.getMessage());

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid or malformed request body.",
                null
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException exception) {

        logger.warn("Invalid path or query parameter: {}", exception.getMessage());

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid request parameter format.",
                null
        );
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(
            ResourceNotFoundException exception) {

        String message = resolveMessage(
                exception.getMessage(),
                "The requested resource was not found."
        );
        logger.warn("Resource not found: {}", message);

        return buildResponse(HttpStatus.NOT_FOUND, message, null);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateResource(
            DuplicateResourceException exception) {

        String message = resolveMessage(
                exception.getMessage(),
                "The requested resource already exists."
        );
        logger.warn("Duplicate resource: {}", message);

        return buildResponse(HttpStatus.CONFLICT, message, null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrityViolation(
            DataIntegrityViolationException exception) {

        String rawCause = exception.getMostSpecificCause() != null
                ? exception.getMostSpecificCause().getMessage()
                : "";
        String normalizedCause = rawCause == null ? "" : rawCause.toLowerCase();

        String safeMessage = "The submitted record conflicts with existing data.";
        if (normalizedCause.contains("username")) {
            safeMessage = "Username is already registered.";
        } else if (normalizedCause.contains("email")) {
            safeMessage = "Email address is already registered.";
        }

        logger.warn("Data integrity violation during API request: {}", safeMessage);

        return buildResponse(HttpStatus.CONFLICT, safeMessage, null);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessRule(
            BusinessRuleException exception) {

        String message = resolveMessage(
                exception.getMessage(),
                "The request violates a safeguarding workflow rule."
        );
        logger.warn("Business rule violation: {}", message);

        return buildResponse(exception.getStatus(), message, null);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleMaxUploadSize(
            MaxUploadSizeExceededException exception) {

        logger.warn("Evidence upload exceeded max size: {}", exception.getMessage());

        return buildResponse(
                HttpStatus.CONTENT_TOO_LARGE,
                "Uploaded evidence file exceeds the maximum allowed size (10 MB).",
                null
        );
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingPart(
            MissingServletRequestPartException exception) {

        logger.warn("Missing multipart request part: {}", exception.getMessage());

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Required file or request part is missing.",
                null
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(
            AccessDeniedException exception) {

        logger.warn("Access denied: {}", exception.getMessage());

        return buildResponse(
                HttpStatus.FORBIDDEN,
                "You do not have permission to perform this action.",
                null
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgument(
            IllegalArgumentException exception) {

        String message = resolveMessage(
                exception.getMessage(),
                "Invalid request parameters."
        );
        logger.warn("Invalid request argument: {}", message);

        return buildResponse(HttpStatus.BAD_REQUEST, message, null);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalState(
            IllegalStateException exception) {

        logger.error("Unexpected application state:", exception);

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "The application encountered an unexpected internal state.",
                null
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleGeneralException(
            Exception exception) {

        logger.error("Unexpected API exception:", exception);

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred. Please try again later.",
                null
        );
    }

    private ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatus status,
            String message,
            Map<String, String> fieldErrors) {

        ApiErrorResponse body = new ApiErrorResponse(
                OffsetDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                fieldErrors
        );

        return ResponseEntity.status(status).body(body);
    }

    private String resolveMessage(String message, String fallback) {
        return (message == null || message.isBlank()) ? fallback : message;
    }
}
