package com.resumeanalyzer.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for validating and preprocessing a target job title and description.
 */
public record JobValidationRequest(
        @NotBlank(message = "Job title cannot be empty.")
        String jobTitle,
        @NotBlank(message = "Job description cannot be empty.")
        String jobDescription
) {
}

