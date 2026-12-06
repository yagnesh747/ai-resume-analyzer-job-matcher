package com.resumeanalyzer.exception;

/**
 * Thrown when a PDF or DOCX file cannot be parsed (e.g., corrupted, encrypted, or scanned with no text).
 */
public class FileParsingException extends RuntimeException {

    public FileParsingException(String message) {
        super(message);
    }

    public FileParsingException(String message, Throwable cause) {
        super(message, cause);
    }
}

