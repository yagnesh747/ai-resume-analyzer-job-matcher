package com.resumeanalyzer.dto;

import java.util.List;
import java.util.Map;

/**
 * Complete explainable matching result produced by the AI/ML matching engine.
 */
public record MatchingResponse(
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
        List<String> resumeSkills,
        List<String> jobSkills,
        Map<String, List<String>> resumeSkillsByCategory,
        Map<String, List<String>> jobSkillsByCategory,
        List<String> resumeKeywords,
        List<String> jobKeywords,
        List<String> improvementSuggestions,
        String scoreFormulaExplanation,
        String disclaimer
) {
}
