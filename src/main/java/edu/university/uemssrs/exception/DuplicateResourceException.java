package edu.university.uemssrs.exception;

/**
 * Exception thrown when an attempt is made to create
 * a resource that already exists.
 *
 * Examples:
 * - Duplicate username.
 * - Duplicate email address.
 * - Duplicate resource identifiers.
 */
public class DuplicateResourceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates an exception with a descriptive message.
     *
     * @param message explanation of the duplicate resource
     */
    public DuplicateResourceException(String message) {
        super(message);
    }

    /**
     * Creates an exception with a descriptive message
     * and the original cause.
     *
     * @param message explanation of the duplicate resource
     * @param cause original exception
     */
    public DuplicateResourceException(String message, Throwable cause) {
        super(message, cause);
    }
}