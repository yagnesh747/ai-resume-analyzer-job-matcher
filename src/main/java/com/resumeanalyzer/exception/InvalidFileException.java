package com.resumeanalyzer.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when an uploaded resume file fails size, extension, or signature validation.
 */
public class InvalidFileException extends RuntimeException {

    private final HttpStatus status;

    public InvalidFileException(String message) {
        this(message, HttpStatus.BAD_REQUEST);
    }

    public InvalidFileException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}

