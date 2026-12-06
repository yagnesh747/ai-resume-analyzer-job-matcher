package com.resumeanalyzer.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

/**
 * Request payload for generating a downloadable PDF analysis report.
 */
public record ReportRequest(
        @NotBlank(message = "Job title is required for report generation.")
        String jobTitle,
        String analysisTimestamp,
        double combinedScore,
        double skillMatchScore,
        double textSimilarityScore,
        int totalJobSkills,
        int matchedSkillCount,
        int inferredSkillCount,
        List<String> matchedSkills,
        List<String> explicitlyMatchedSkills,
        List<String> manuallyConfirmedSkills,
        List<MatchedSkillEvidence> matchedSkillsWithEvidence,
        List<InferredSkillEvidence> inferredSkills,
        List<String> skillsNotDetected,
        List<String> resumeKeywords,
        List<String> jobKeywords,
        List<String> improvementSuggestions,
        String scoreFormulaExplanation,
        String disclaimer
) {
}
