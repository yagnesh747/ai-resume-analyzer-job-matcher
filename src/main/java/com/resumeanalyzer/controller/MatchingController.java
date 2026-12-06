package com.resumeanalyzer.controller;

import com.resumeanalyzer.dto.MatchingRequest;
import com.resumeanalyzer.dto.MatchingResponse;
import com.resumeanalyzer.ml.SkillDictionary;
import com.resumeanalyzer.service.MatchingService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * REST endpoint for running resume-to-job AI/ML matching and retrieving skill dictionary metadata.
 */
@RestController
@RequestMapping("/api/matching")
public class MatchingController {

    private final MatchingService matchingService;
    private final SkillDictionary skillDictionary;

    public MatchingController(MatchingService matchingService, SkillDictionary skillDictionary) {
        this.matchingService = matchingService;
        this.skillDictionary = skillDictionary;
    }

    @PostMapping(value = "/analyze", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MatchingResponse> analyzeMatch(@Valid @RequestBody MatchingRequest request) {
        MatchingResponse response = matchingService.analyze(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/skills-dictionary")
    public ResponseEntity<Map<String, Object>> getSkillsDictionary() {
        List<String> skills = skillDictionary.getAllDefinitions().stream()
                .map(SkillDictionary.SkillDefinition::canonicalName)
                .toList();
        return ResponseEntity.ok(Map.of(
                "categories", skillDictionary.getCategoryOrder(),
                "skills", skills
        ));
    }
}

