package com.resumeanalyzer.repository;

import com.resumeanalyzer.entity.AnalysisHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Spring Data JPA repository for recent anonymized resume match history records.
 */
public interface AnalysisHistoryRepository extends JpaRepository<AnalysisHistoryEntity, Long> {

    List<AnalysisHistoryEntity> findTop20ByOrderByIdDesc();
}
