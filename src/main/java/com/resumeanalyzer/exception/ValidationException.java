package com.resumeanalyzer.exception;

/**
 * Thrown when request text, job title, or job description inputs fail validation rules.
 */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}

