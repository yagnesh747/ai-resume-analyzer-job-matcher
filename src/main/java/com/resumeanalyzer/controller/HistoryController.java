package com.resumeanalyzer.controller;

import com.resumeanalyzer.dto.AnalysisHistoryItem;
import com.resumeanalyzer.service.AnalysisHistoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for listing and deleting anonymized resume match history entries.
 */
@RestController
@RequestMapping("/api/history")
public class HistoryController {

    private final AnalysisHistoryService historyService;

    public HistoryController(AnalysisHistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    public ResponseEntity<List<AnalysisHistoryItem>> getRecentHistory() {
        return ResponseEntity.ok(historyService.getRecentHistory());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEntry(@PathVariable Long id) {
        if (!historyService.deleteHistoryEntry(id)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> clearAllHistory() {
        historyService.clearHistory();
        return ResponseEntity.noContent().build();
    }
}
