package com.resumeanalyzer.service;

import com.resumeanalyzer.dto.MatchingRequest;
import com.resumeanalyzer.dto.MatchingResponse;
import com.resumeanalyzer.exception.ValidationException;
import com.resumeanalyzer.ml.MatchingEngine;
import com.resumeanalyzer.preprocessing.TextPreprocessor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Coordinates input validation, execution of the AI/ML resume-to-job matching engine,
 * and integrity signing of the returned analysis report payload.
 */
@Service
public class MatchingService {

    private final JobService jobService;
    private final MatchingEngine matchingEngine;
    private final TextPreprocessor textPreprocessor;
    private final ReportIntegrityService reportIntegrityService;
    private final AnalysisHistoryService analysisHistoryService;

    public MatchingService(
            JobService jobService,
            MatchingEngine matchingEngine,
            TextPreprocessor textPreprocessor
    ) {
        this(jobService, matchingEngine, textPreprocessor, new ReportIntegrityService(), null);
    }

    public MatchingService(
            JobService jobService,
            MatchingEngine matchingEngine,
            TextPreprocessor textPreprocessor,
            ReportIntegrityService reportIntegrityService
    ) {
        this(jobService, matchingEngine, textPreprocessor, reportIntegrityService, null);
    }

    @Autowired
    public MatchingService(
            JobService jobService,
            MatchingEngine matchingEngine,
            TextPreprocessor textPreprocessor,
            ReportIntegrityService reportIntegrityService,
            AnalysisHistoryService analysisHistoryService
    ) {
        this.jobService = jobService;
        this.matchingEngine = matchingEngine;
        this.textPreprocessor = textPreprocessor;
        this.reportIntegrityService = reportIntegrityService != null
                ? reportIntegrityService
                : new ReportIntegrityService();
        this.analysisHistoryService = analysisHistoryService;
    }

    /**
     * Validates all inputs, executes the explainable matching pipeline, signs the payload,
     * and records an anonymized summary in analysis history if persistence is configured.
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

        MatchingResponse result = matchingEngine.analyze(
                validatedJob.jobTitle(),
                validatedJob.cleanedDescription(),
                cleanedResume,
                request.customResumeSkills(),
                request.customJobSkills()
        );
        MatchingResponse signedResult = result.withReportSignature(reportIntegrityService.sign(result));
        if (analysisHistoryService != null) {
            analysisHistoryService.recordAnalysis(signedResult);
        }
        return signedResult;
    }
}
