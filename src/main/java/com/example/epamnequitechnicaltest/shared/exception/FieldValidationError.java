package com.example.epamnequitechnicaltest.shared.exception;

/**
 * One field-level constraint violation included in the {@code errors}
 * property of a validation problem detail.
 *
 * @param field   the name of the offending request field
 * @param message the constraint violation message
 */
public record FieldValidationError(String field, String message) {
}