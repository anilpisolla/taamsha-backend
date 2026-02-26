package com.taamsha.exception;

// ── Business rule violation → 422 ────────────────────────────
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
