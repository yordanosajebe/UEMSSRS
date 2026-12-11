package edu.university.uemssrs.validation;

import org.springframework.data.domain.Pageable;

import java.util.UUID;

/**
 * Shared validation and normalization helpers used across services and controllers.
 */
public final class ValidationUtils {

    private ValidationUtils() {
        // Prevent instantiation
    }

    public static UUID requireId(UUID id, String fieldName) {
        if (id == null) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return id;
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static String requireNonBlankMaxLength(String value, String fieldName, int maxLength) {
        String trimmed = requireNonBlank(value, fieldName);
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(
                    fieldName + " cannot exceed " + maxLength + " characters."
            );
        }
        return trimmed;
    }

    public static String normalizeOptionalMaxLength(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(
                    fieldName + " cannot exceed " + maxLength + " characters."
            );
        }
        return trimmed;
    }

    public static Pageable requirePageable(Pageable pageable) {
        if (pageable == null) {
            throw new IllegalArgumentException("Pagination information is required.");
        }
        return pageable;
    }
}
