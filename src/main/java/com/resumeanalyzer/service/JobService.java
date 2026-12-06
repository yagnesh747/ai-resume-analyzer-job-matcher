package com.resumeanalyzer.service;

import com.resumeanalyzer.dto.JobValidationResponse;
import com.resumeanalyzer.exception.ValidationException;
import com.resumeanalyzer.ml.KeywordExtractor;
import com.resumeanalyzer.ml.SkillExtractor;
import com.resumeanalyzer.preprocessing.TextPreprocessor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Validates, cleans, and prepares target job titles and descriptions for skill and TF-IDF matching.
 */
@Service
public class JobService {

    private static final int MIN_TITLE_LENGTH = 2;
    private static final int MIN_DESCRIPTION_WORDS = 3;

    private final TextPreprocessor textPreprocessor;
    private final SkillExtractor skillExtractor;
    private final KeywordExtractor keywordExtractor;

    public JobService(
            TextPreprocessor textPreprocessor,
            SkillExtractor skillExtractor,
            KeywordExtractor keywordExtractor
    ) {
        this.textPreprocessor = textPreprocessor;
        this.skillExtractor = skillExtractor;
        this.keywordExtractor = keywordExtractor;
    }

    /**
     * Validates and preprocesses job title and job description inputs.
     */
    public JobValidationResponse validateAndPrepare(String jobTitle, String jobDescription) {
        if (jobTitle == null || jobTitle.isBlank()) {
            throw new ValidationException("Job title cannot be empty.");
        }
        String cleanTitle = jobTitle.trim().replaceAll("\\s+", " ");
        if (cleanTitle.length() < MIN_TITLE_LENGTH) {
            throw new ValidationException("Job title must be at least 2 characters long.");
        }

        if (jobDescription == null || jobDescription.isBlank()) {
            throw new ValidationException("Job description cannot be empty.");
        }
        String cleanDescription = textPreprocessor.cleanText(jobDescription);
        if (textPreprocessor.countWords(cleanDescription) < MIN_DESCRIPTION_WORDS) {
            throw new ValidationException("Job description is too short. Please provide a complete job description.");
        }

        List<String> identifiedSkills = skillExtractor.extractSkills(cleanDescription);
        Map<String, List<String>> categorizedSkills = skillExtractor.categorizeSkills(identifiedSkills);
        List<String> keywords = keywordExtractor.extractTopKeywords(cleanDescription, 20);

        String message = identifiedSkills.isEmpty()
                ? "Job description validated. Note: No technical dictionary skills were detected; TF-IDF text matching will still run."
                : "Job description validated and " + identifiedSkills.size() + " technical skill(s) identified.";

        return new JobValidationResponse(
                true,
                cleanTitle,
                cleanDescription,
                identifiedSkills,
                categorizedSkills,
                keywords,
                message
        );
    }
}

