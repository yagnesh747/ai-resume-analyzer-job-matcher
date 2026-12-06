package com.resumeanalyzer.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for analyzing manually pasted or edited resume text.
 */
public record ResumeTextRequest(
        @NotBlank(message = "Resume text cannot be empty.")
        String text
) {
}

