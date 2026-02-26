package com.taamsha.exception;

// ── Duplicate key / unique constraint → 409 ──────────────────
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String resourceName, String field, Object value) {
        super(String.format("%s already exists with %s: '%s'", resourceName, field, value));
    }
}
