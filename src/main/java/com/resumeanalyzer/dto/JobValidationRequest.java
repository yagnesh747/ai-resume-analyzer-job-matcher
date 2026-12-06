package com.resumeanalyzer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for validating and preprocessing a target job title and description.
 */
public record JobValidationRequest(
        @NotBlank(message = "Job title cannot be empty.")
        @Size(max = 200, message = "Job title cannot exceed 200 characters.")
        String jobTitle,
        @NotBlank(message = "Job description cannot be empty.")
        @Size(max = 100000, message = "Job description cannot exceed 100,000 characters.")
        String jobDescription
) {
}
