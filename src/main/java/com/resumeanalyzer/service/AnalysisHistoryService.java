package com.resumeanalyzer.service;

import com.resumeanalyzer.dto.AnalysisHistoryItem;
import com.resumeanalyzer.dto.MatchingResponse;
import com.resumeanalyzer.entity.AnalysisHistoryEntity;
import com.resumeanalyzer.repository.AnalysisHistoryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * Manages persisted anonymized analysis summaries while enforcing zero-PII storage
 * (no raw resume text, evidence quotes, or uploaded file metadata are persisted).
 */
@Service
public class AnalysisHistoryService {

    private static final String DELIMITER = " | ";
    private static final int MAX_SUMMARY_LENGTH = 2000;

    private final AnalysisHistoryRepository repository;
    private final boolean persistHistory;

    public AnalysisHistoryService(
            AnalysisHistoryRepository repository,
            @Value("${app.privacy.persist-history:true}") boolean persistHistory
    ) {
        this.repository = repository;
        this.persistHistory = persistHistory;
    }

    @Transactional
    public void recordAnalysis(MatchingResponse response) {
        if (!persistHistory || response == null) {
            return;
        }
        AnalysisHistoryEntity entity = new AnalysisHistoryEntity();
        entity.setJobTitle(truncate(safeString(response.jobTitle(), "Target Role"), 200));
        entity.setAnalysisTimestamp(truncate(safeString(response.analysisTimestamp(), ""), 64));
        entity.setCombinedScore(response.combinedScore());
        entity.setSkillMatchScore(response.skillMatchScore());
        entity.setTextSimilarityScore(response.textSimilarityScore());
        entity.setTotalJobSkills(response.totalJobSkills());
        entity.setMatchedSkillCount(response.matchedSkillCount());
        entity.setInferredSkillCount(response.inferredSkillCount());
        entity.setMatchedSkillsSummary(serializeSkills(response.matchedSkills()));
        entity.setMissingSkillsSummary(serializeSkills(response.skillsNotDetected()));
        repository.save(entity);
    }

    @Transactional(readOnly = true)
    public List<AnalysisHistoryItem> getRecentHistory() {
        return repository.findTop20ByOrderByIdDesc().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public boolean deleteHistoryEntry(Long id) {
        if (id == null || !repository.existsById(id)) {
            return false;
        }
        repository.deleteById(id);
        return true;
    }

    @Transactional
    public void clearHistory() {
        repository.deleteAll();
    }

    private AnalysisHistoryItem toDto(AnalysisHistoryEntity entity) {
        return new AnalysisHistoryItem(
                entity.getId(),
                entity.getJobTitle(),
                entity.getAnalysisTimestamp(),
                entity.getCombinedScore(),
                entity.getSkillMatchScore(),
                entity.getTextSimilarityScore(),
                entity.getTotalJobSkills(),
                entity.getMatchedSkillCount(),
                entity.getInferredSkillCount(),
                deserializeSkills(entity.getMatchedSkillsSummary()),
                deserializeSkills(entity.getMissingSkillsSummary())
        );
    }

    private String serializeSkills(List<String> skills) {
        if (skills == null || skills.isEmpty()) {
            return "";
        }
        return truncate(String.join(DELIMITER, skills), MAX_SUMMARY_LENGTH);
    }

    private List<String> deserializeSkills(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split("\\s*\\|\\s*"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private String safeString(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value == null ? "" : value;
        }
        return value.substring(0, maxLength);
    }
}
