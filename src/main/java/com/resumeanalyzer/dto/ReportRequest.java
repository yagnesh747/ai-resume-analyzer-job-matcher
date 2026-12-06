package com.resumeanalyzer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Request payload for generating a downloadable PDF analysis report.
 */
public record ReportRequest(
        @NotBlank(message = "Job title is required for report generation.")
        @Size(max = 200, message = "Job title cannot exceed 200 characters.")
        String jobTitle,
        @Size(max = 100, message = "Analysis timestamp cannot exceed 100 characters.")
        String analysisTimestamp,
        double combinedScore,
        double skillMatchScore,
        double textSimilarityScore,
        int totalJobSkills,
        int matchedSkillCount,
        int inferredSkillCount,
        @Size(max = 200)
        List<String> matchedSkills,
        @Size(max = 200)
        List<String> explicitlyMatchedSkills,
        @Size(max = 200)
        List<String> manuallyConfirmedSkills,
        @Size(max = 200)
        List<MatchedSkillEvidence> matchedSkillsWithEvidence,
        @Size(max = 200)
        List<InferredSkillEvidence> inferredSkills,
        @Size(max = 200)
        List<String> skillsNotDetected,
        @Size(max = 200)
        List<String> resumeKeywords,
        @Size(max = 200)
        List<String> jobKeywords,
        @Size(max = 100)
        List<String> improvementSuggestions,
        @Size(max = 2000)
        String scoreFormulaExplanation,
        @Size(max = 2000)
        String disclaimer,
        @Size(max = 256)
        String reportSignature
) {
}
