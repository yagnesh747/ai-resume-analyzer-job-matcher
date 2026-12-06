package com.resumeanalyzer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for analyzing manually pasted or edited resume text.
 */
public record ResumeTextRequest(
        @NotBlank(message = "Resume text cannot be empty.")
        @Size(max = 150000, message = "Resume text cannot exceed 150,000 characters.")
        String text
) {
}
