package com.resumeanalyzer.service;

import com.resumeanalyzer.dto.JobValidationResponse;
import com.resumeanalyzer.exception.ValidationException;
import com.resumeanalyzer.ml.KeywordExtractor;
import com.resumeanalyzer.ml.SkillDictionary;
import com.resumeanalyzer.ml.SkillExtractor;
import com.resumeanalyzer.preprocessing.TextPreprocessor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JobServiceTest {

    private JobService jobService;

    @BeforeEach
    void setUp() {
        TextPreprocessor preprocessor = new TextPreprocessor();
        SkillExtractor skillExtractor = new SkillExtractor(new SkillDictionary(), preprocessor);
        KeywordExtractor keywordExtractor = new KeywordExtractor(preprocessor);
        jobService = new JobService(preprocessor, skillExtractor, keywordExtractor);
    }

    @Test
    void validateAndPreparePreservesExactJobTitleAndExtractsSkills() {
        String title = "Junior Java Developer - Spring Boot & SQL";
        String jd = "We are seeking a Java developer with OOP, Collections Framework, Spring Boot, REST APIs, MySQL, and Git.";

        JobValidationResponse res = jobService.validateAndPrepare("  " + title + "  ", jd);

        assertTrue(res.valid());
        assertEquals(title, res.jobTitle());
        assertTrue(res.identifiedSkills().contains("Java"));
        assertTrue(res.identifiedSkills().contains("Collections Framework"));
        assertTrue(res.identifiedSkills().contains("Spring Boot"));
    }

    @Test
    void validateThrowsClearErrorsForEmptyOrTooShortInputs() {
        assertThrows(ValidationException.class, () -> jobService.validateAndPrepare("  ", "Valid JD with Java SQL Docker"));
        assertThrows(ValidationException.class, () -> jobService.validateAndPrepare("A", "Valid JD with Java SQL Docker"));
        assertThrows(ValidationException.class, () -> jobService.validateAndPrepare("Java Dev", "   "));
        assertThrows(ValidationException.class, () -> jobService.validateAndPrepare("Java Dev", "Two words"));
    }
}

