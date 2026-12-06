package com.resumeanalyzer.dto;

import java.util.List;

/**
 * Privacy-safe summary view of a previously executed resume-to-job analysis.
 */
public record AnalysisHistoryItem(
        Long id,
        String jobTitle,
        String analysisTimestamp,
        double combinedScore,
        double skillMatchScore,
        double textSimilarityScore,
        int totalJobSkills,
        int matchedSkillCount,
        int inferredSkillCount,
        List<String> matchedSkills,
        List<String> missingSkills
) {
}
