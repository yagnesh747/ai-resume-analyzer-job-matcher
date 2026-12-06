package com.resumeanalyzer.dto;

import java.util.List;
import java.util.Map;

/**
 * Response returned after validating and preprocessing a job description.
 */
public record JobValidationResponse(
        boolean valid,
        String jobTitle,
        String cleanedDescription,
        List<String> identifiedSkills,
        Map<String, List<String>> categorizedSkills,
        List<String> keywords,
        String message
) {
}

