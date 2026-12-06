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
        String disclaimer,
        String reportSignature
) {
    public MatchingResponse(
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
        this(
                jobTitle, analysisTimestamp, combinedScore, skillMatchScore, textSimilarityScore,
                totalJobSkills, matchedSkillCount, inferredSkillCount, matchedSkills,
                explicitlyMatchedSkills, manuallyConfirmedSkills, matchedSkillsWithEvidence,
                inferredSkills, skillsNotDetected, resumeSkills, jobSkills, resumeSkillsByCategory,
                jobSkillsByCategory, resumeKeywords, jobKeywords, improvementSuggestions,
                scoreFormulaExplanation, disclaimer, null
        );
    }

    public MatchingResponse withReportSignature(String signature) {
        return new MatchingResponse(
                jobTitle, analysisTimestamp, combinedScore, skillMatchScore, textSimilarityScore,
                totalJobSkills, matchedSkillCount, inferredSkillCount, matchedSkills,
                explicitlyMatchedSkills, manuallyConfirmedSkills, matchedSkillsWithEvidence,
                inferredSkills, skillsNotDetected, resumeSkills, jobSkills, resumeSkillsByCategory,
                jobSkillsByCategory, resumeKeywords, jobKeywords, improvementSuggestions,
                scoreFormulaExplanation, disclaimer, signature
        );
    }
}
