package com.resumeanalyzer.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Persists anonymized resume-to-job match summary metrics for user history tracking.
 * Intentionally excludes raw resume text, uploaded file bytes, and quoted evidence snippets
 * to honor zero-PII storage privacy guarantees.
 */
@Entity
@Table(name = "analysis_history")
public class AnalysisHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "job_title", nullable = false, length = 200)
    private String jobTitle;

    @Column(name = "analysis_timestamp", nullable = false, length = 64)
    private String analysisTimestamp;

    @Column(name = "combined_score", nullable = false)
    private double combinedScore;

    @Column(name = "skill_match_score", nullable = false)
    private double skillMatchScore;

    @Column(name = "text_similarity_score", nullable = false)
    private double textSimilarityScore;

    @Column(name = "total_job_skills", nullable = false)
    private int totalJobSkills;

    @Column(name = "matched_skill_count", nullable = false)
    private int matchedSkillCount;

    @Column(name = "inferred_skill_count", nullable = false)
    private int inferredSkillCount;

    @Column(name = "matched_skills_summary", nullable = false, length = 2000)
    private String matchedSkillsSummary;

    @Column(name = "missing_skills_summary", nullable = false, length = 2000)
    private String missingSkillsSummary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public AnalysisHistoryEntity() {
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    public String getAnalysisTimestamp() {
        return analysisTimestamp;
    }

    public void setAnalysisTimestamp(String analysisTimestamp) {
        this.analysisTimestamp = analysisTimestamp;
    }

    public double getCombinedScore() {
        return combinedScore;
    }

    public void setCombinedScore(double combinedScore) {
        this.combinedScore = combinedScore;
    }

    public double getSkillMatchScore() {
        return skillMatchScore;
    }

    public void setSkillMatchScore(double skillMatchScore) {
        this.skillMatchScore = skillMatchScore;
    }

    public double getTextSimilarityScore() {
        return textSimilarityScore;
    }

    public void setTextSimilarityScore(double textSimilarityScore) {
        this.textSimilarityScore = textSimilarityScore;
    }

    public int getTotalJobSkills() {
        return totalJobSkills;
    }

    public void setTotalJobSkills(int totalJobSkills) {
        this.totalJobSkills = totalJobSkills;
    }

    public int getMatchedSkillCount() {
        return matchedSkillCount;
    }

    public void setMatchedSkillCount(int matchedSkillCount) {
        this.matchedSkillCount = matchedSkillCount;
    }

    public int getInferredSkillCount() {
        return inferredSkillCount;
    }

    public void setInferredSkillCount(int inferredSkillCount) {
        this.inferredSkillCount = inferredSkillCount;
    }

    public String getMatchedSkillsSummary() {
        return matchedSkillsSummary;
    }

    public void setMatchedSkillsSummary(String matchedSkillsSummary) {
        this.matchedSkillsSummary = matchedSkillsSummary;
    }

    public String getMissingSkillsSummary() {
        return missingSkillsSummary;
    }

    public void setMissingSkillsSummary(String missingSkillsSummary) {
        this.missingSkillsSummary = missingSkillsSummary;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
