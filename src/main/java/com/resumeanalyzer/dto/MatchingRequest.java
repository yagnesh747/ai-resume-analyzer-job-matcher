package com.resumeanalyzer.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

/**
 * Request payload for running the full resume-to-job matching analysis.
 * Supports optional user-reviewed skill overrides from the Extracted Text Review stage.
 */
public record MatchingRequest(
        @NotBlank(message = "Job title cannot be empty.")
        String jobTitle,
        @NotBlank(message = "Job description cannot be empty.")
        String jobDescription,
        @NotBlank(message = "Resume text cannot be empty.")
        String resumeText,
        List<String> customResumeSkills,
        List<String> customJobSkills
) {
}

