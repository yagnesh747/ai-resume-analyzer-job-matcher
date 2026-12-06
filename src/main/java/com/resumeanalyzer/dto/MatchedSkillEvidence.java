package com.resumeanalyzer.dto;

/**
 * Represents a matched technical skill paired with its category, source section,
 * match type (EXPLICIT or USER_CONFIRMED), and exact supporting resume sentence/line.
 */
public record MatchedSkillEvidence(
        String skill,
        String category,
        String section,
        String matchType,
        String evidenceSnippet
) {
    public MatchedSkillEvidence(String skill, String category, String evidenceSnippet) {
        this(skill, category, "Resume Text", "EXPLICIT", evidenceSnippet);
    }
}
