package com.resumeanalyzer.service;

import com.resumeanalyzer.dto.JobValidationResponse;
import com.resumeanalyzer.dto.MatchingRequest;
import com.resumeanalyzer.dto.MatchingResponse;
import com.resumeanalyzer.exception.ValidationException;
import com.resumeanalyzer.ml.MatchingEngine;
import com.resumeanalyzer.preprocessing.TextPreprocessor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchingServiceMockitoTest {

    @Mock
    private JobService jobService;

    @Mock
    private MatchingEngine matchingEngine;

    @Mock
    private TextPreprocessor textPreprocessor;

    @InjectMocks
    private MatchingService matchingService;

    @Test
    void analyzeDelegatesToJobServiceAndMatchingEngine() {
        MatchingRequest req = new MatchingRequest(
                "Java Developer",
                "Need Java and Spring Boot",
                "Experienced Java and Spring Boot engineer",
                null,
                null
        );

        when(textPreprocessor.cleanText(req.resumeText())).thenReturn(req.resumeText());
        when(textPreprocessor.countWords(req.resumeText())).thenReturn(6);
        when(jobService.validateAndPrepare("Java Developer", "Need Java and Spring Boot"))
                .thenReturn(new JobValidationResponse(true, "Java Developer", "Need Java and Spring Boot",
                        List.of("Java", "Spring Boot"), Map.of(), List.of("java", "spring"), "Valid"));

        MatchingResponse expected = new MatchingResponse(
                "Java Developer", "2026-12-06 14:00:00", 90.0, 100.0, 66.67,
                2, 2, 0,
                List.of("Java", "Spring Boot"),
                List.of("Java", "Spring Boot"),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of("Java", "Spring Boot"), List.of("Java", "Spring Boot"),
                Map.of(), Map.of(), List.of(), List.of(), List.of(),
                "Formula", "Disclaimer"
        );
        when(matchingEngine.analyze(eq("Java Developer"), eq("Need Java and Spring Boot"),
                eq(req.resumeText()), isNull(), isNull())).thenReturn(expected);

        MatchingResponse actual = matchingService.analyze(req);

        assertEquals(90.0, actual.combinedScore());
        verify(jobService, times(1)).validateAndPrepare("Java Developer", "Need Java and Spring Boot");
        verify(matchingEngine, times(1)).analyze("Java Developer", "Need Java and Spring Boot",
                req.resumeText(), null, null);
    }

    @Test
    void analyzeThrowsValidationExceptionOnBlankResume() {
        MatchingRequest req = new MatchingRequest("Java Developer", "Need Java", "   ", null, null);
        assertThrows(ValidationException.class, () -> matchingService.analyze(req));
        verifyNoInteractions(matchingEngine);
    }
}

