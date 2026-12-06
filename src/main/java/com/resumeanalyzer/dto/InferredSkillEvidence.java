package com.resumeanalyzer.dto;

/**
 * Represents a job requirement inferred from a closely related skill explicitly found
 * in the resume text, kept separate from explicit matches to avoid false-positive score inflation.
 */
public record InferredSkillEvidence(
        String skill,
        String category,
        String inferredFrom,
        String section,
        String evidenceSnippet,
        String reason
) {
}

