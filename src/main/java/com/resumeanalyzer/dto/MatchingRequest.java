package com.resumeanalyzer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Request payload for running the full resume-to-job matching analysis.
 * Supports optional user-reviewed skill overrides from the Extracted Text Review stage.
 */
public record MatchingRequest(
        @NotBlank(message = "Job title cannot be empty.")
        @Size(max = 200, message = "Job title cannot exceed 200 characters.")
        String jobTitle,
        @NotBlank(message = "Job description cannot be empty.")
        @Size(max = 100000, message = "Job description cannot exceed 100,000 characters.")
        String jobDescription,
        @NotBlank(message = "Resume text cannot be empty.")
        @Size(max = 150000, message = "Resume text cannot exceed 150,000 characters.")
        String resumeText,
        @Size(max = 100, message = "Custom resume skills list cannot exceed 100 items.")
        List<String> customResumeSkills,
        @Size(max = 100, message = "Custom job skills list cannot exceed 100 items.")
        List<String> customJobSkills
) {
}
