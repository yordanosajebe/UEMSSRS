package edu.university.uemssrs.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception representing a domain/business rule violation or conflict.
 */
public class BusinessRuleException extends RuntimeException {

    private final HttpStatus status;

    public BusinessRuleException(String message) {
        this(HttpStatus.CONFLICT, message);
    }

    public BusinessRuleException(HttpStatus status, String message) {
        super(message);
        this.status = status == null ? HttpStatus.BAD_REQUEST : status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
