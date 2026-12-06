package com.resumeanalyzer.preprocessing;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TextPreprocessorTest {

    private TextPreprocessor preprocessor;

    @BeforeEach
    void setUp() {
        preprocessor = new TextPreprocessor();
    }

    @Test
    void cleanTextRemovesControlCharsZeroWidthAndNormalizesBulletsAndDashes() {
        String raw = "\uFEFF• Core\u200B Java\u00A0– Built\tSpring   Boot\r\n\r\n\r\n◦ REST APIs";
        String cleaned = preprocessor.cleanText(raw);

        assertEquals("Core Java - Built Spring Boot\n\nREST APIs", cleaned);
        assertEquals(8, preprocessor.countWords(cleaned));
    }

    @Test
    void normalizeForMatchingPreservesTechnicalSymbols() {
        String raw = "Skills: C++, C#, .NET, Node.js, Scikit-learn, CI/CD!";
        String normalized = preprocessor.normalizeForMatching(raw);

        assertTrue(normalized.contains("c++"));
        assertTrue(normalized.contains("c#"));
        assertTrue(normalized.contains(".net"));
        assertTrue(normalized.contains("node.js"));
        assertTrue(normalized.contains("scikit-learn"));
        assertTrue(normalized.contains("ci/cd"));
    }

    @Test
    void normalizeSynonymsMapsCoreJavaAndOopAndSpringVariants() {
        String raw = "Core Java, Object-Oriented Programming (OOP), Data Structures and Algorithms, Spring Data JPA, Spring Security.";
        String normalized = preprocessor.normalizeSynonyms(raw);

        assertTrue(normalized.contains("java"));
        assertTrue(normalized.contains("oop"));
        assertTrue(normalized.contains("dsa"));
        assertTrue(normalized.contains("spring_data_jpa"));
        assertTrue(normalized.contains("spring_security"));
    }

    @Test
    void countWordsReturnsZeroOnBlankInput() {
        assertEquals(0, preprocessor.countWords(null));
        assertEquals(0, preprocessor.countWords("   \n\t  "));
    }
}

