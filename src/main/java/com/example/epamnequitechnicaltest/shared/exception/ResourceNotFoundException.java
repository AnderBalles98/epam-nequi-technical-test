package com.example.epamnequitechnicaltest.shared.exception;

/**
 * Signals that a domain resource does not exist. Kept generic (resource
 * name plus identifier of any type) so every bounded context can reuse it
 * instead of declaring per-module variants.
 */
public class ResourceNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String resource;

    /** Identifier of any type (e.g. {@code Long} or a code string) of the missing resource. */
    private final Object id;

    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " not found: " + id);
        this.resource = resource;
        this.id = id;
    }

    public String getResource() {
        return resource;
    }

    public Object getId() {
        return id;
    }
}