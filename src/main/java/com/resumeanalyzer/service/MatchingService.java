package com.resumeanalyzer.service;

import com.resumeanalyzer.dto.MatchingRequest;
import com.resumeanalyzer.dto.MatchingResponse;
import com.resumeanalyzer.exception.ValidationException;
import com.resumeanalyzer.ml.MatchingEngine;
import com.resumeanalyzer.preprocessing.TextPreprocessor;
import org.springframework.stereotype.Service;

/**
 * Coordinates input validation and execution of the AI/ML resume-to-job matching engine.
 */
@Service
public class MatchingService {

    private final JobService jobService;
    private final MatchingEngine matchingEngine;
    private final TextPreprocessor textPreprocessor;

    public MatchingService(
            JobService jobService,
            MatchingEngine matchingEngine,
            TextPreprocessor textPreprocessor
    ) {
        this.jobService = jobService;
        this.matchingEngine = matchingEngine;
        this.textPreprocessor = textPreprocessor;
    }

    /**
     * Validates all inputs and executes the explainable matching pipeline.
     */
    public MatchingResponse analyze(MatchingRequest request) {
        if (request == null) {
            throw new ValidationException("Matching request payload cannot be null.");
        }

        if (request.resumeText() == null || request.resumeText().isBlank()) {
            throw new ValidationException("Resume text cannot be empty. Please upload a resume or paste resume text.");
        }
        String cleanedResume = textPreprocessor.cleanText(request.resumeText());
        if (textPreprocessor.countWords(cleanedResume) < 2) {
            throw new ValidationException("Resume text is too short for meaningful analysis.");
        }

        var validatedJob = jobService.validateAndPrepare(request.jobTitle(), request.jobDescription());

        return matchingEngine.analyze(
                validatedJob.jobTitle(),
                validatedJob.cleanedDescription(),
                cleanedResume,
                request.customResumeSkills(),
                request.customJobSkills()
        );
    }
}

