package com.resumeanalyzer.ml;

import com.resumeanalyzer.preprocessing.TextPreprocessor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TfIdfMatcherAndCosineTest {

    private CosineSimilarity cosineSimilarity;
    private TfIdfMatcher tfIdfMatcher;

    @BeforeEach
    void setUp() {
        cosineSimilarity = new CosineSimilarity();
        KeywordExtractor keywordExtractor = new KeywordExtractor(new TextPreprocessor());
        tfIdfMatcher = new TfIdfMatcher(keywordExtractor, cosineSimilarity);
    }

    @Test
    void cosineSimilarityHandlesNullEmptyMismatchedAndZeroVectors() {
        assertEquals(0.0, cosineSimilarity.compute(null, new double[]{1.0}));
        assertEquals(0.0, cosineSimilarity.compute(new double[0], new double[0]));
        assertEquals(0.0, cosineSimilarity.compute(new double[]{1.0, 2.0}, new double[]{1.0}));
        assertEquals(0.0, cosineSimilarity.compute(new double[]{0.0, 0.0}, new double[]{1.0, 2.0}));
        assertEquals(1.0, cosineSimilarity.compute(new double[]{3.0, 4.0}, new double[]{6.0, 8.0}), 1e-9);
    }

    @Test
    void tfIdfUnifiesCoreJavaAndTechnicalSynonyms() {
        String resume = "Built Core Java modules using OOP, RESTful Services, and PostgreSQL.";
        String jd = "Seeking Java developer experienced in Object-Oriented Programming, REST APIs, and Postgres.";

        double similarity = tfIdfMatcher.calculateSimilarityPercentage(resume, jd);
        assertTrue(similarity > 50.0, "Synonym-equivalent texts should align meaningfully, was: " + similarity);
    }

    @Test
    void tfIdfHandlesEmptyInputsAndSublinearDamping() {
        assertEquals(0.0, tfIdfMatcher.calculateSimilarityPercentage("", "Java SQL"));
        assertEquals(0.0, tfIdfMatcher.calculateSimilarityPercentage("Java SQL", "   "));

        String repeated = "Java Java Java Java Java Spring Boot";
        String normal = "Java Spring Boot microservices";
        double sim = tfIdfMatcher.calculateSimilarityPercentage(repeated, normal);
        assertTrue(sim > 35.0 && sim < 100.0);
    }
}

