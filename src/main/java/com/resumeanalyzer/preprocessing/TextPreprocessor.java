package com.resumeanalyzer.preprocessing;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Cleans and normalizes resume and job description text while preserving
 * important technical keywords such as C++, C#, .NET, Node.js, SQL, Java, OOP, DSA, and Spring Boot.
 */
@Component
public class TextPreprocessor {

    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\p{Cntrl}&&[^\n\t]]");
    private static final Pattern ZERO_WIDTH_CHARS = Pattern.compile("[\\u200B\\u200C\\u200D\\uFEFF\\u00A0]");
    private static final Pattern BULLET_CHARS = Pattern.compile("[•●▪▫‣➢➤❖◦]+");
    private static final Pattern DASH_VARIANTS = Pattern.compile("[–—―]");
    private static final Pattern HORIZONTAL_WHITESPACE = Pattern.compile("[ \\t\\x0B\\f]+");
    private static final Pattern MULTIPLE_NEWLINES = Pattern.compile("\\n{3,}");

    /**
     * Ordered multi-word technical synonym normalizations applied for TF-IDF comparison.
     */
    private static final Map<Pattern, String> PHRASE_SYNONYMS = new LinkedHashMap<>();

    static {
        PHRASE_SYNONYMS.put(Pattern.compile("\\bobject[-\\s]+oriented\\s+programming(?:\\s*\\(\\s*oops?\\s*\\))?\\b"), " oop ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\boops\\b"), " oop ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bdata\\s+structures\\s*(?:and|&)\\s*algorithms(?:\\s*\\(\\s*dsa\\s*\\))?\\b"), " dsa ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bdata\\s+structures\\b"), " dsa ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bcore\\s+java\\b|\\bjava\\s+se\\b|\\bj2se\\b"), " java ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bspring[-\\s]*boot\\b|\\bspringboot\\b"), " spring_boot ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bspring\\s+data\\s+jpa\\b|\\bspring\\s+data\\b"), " spring_data_jpa ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bspring\\s+security\\b"), " spring_security ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bspring\\s+framework\\b|\\bspring\\s+mvc\\b|\\bspring\\s+core\\b|\\bspring(?!\\s*-?\\s*boot\\b)(?!\\s+(?:20\\d{2}|19\\d{2}|semester|term|quarter|break|cohort|session|internship|hackathon|hiring|drive|edition|campus|season|fest)\\b)\\b"), " spring_framework ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bcollections\\s+framework\\b|\\bjava\\s+collections\\b|\\bcollections\\s+api\\b"), " collections_framework ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bexception\\s+handling\\b"), " exception_handling ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bmulti[-\\s]*threading\\b"), " multithreading ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bci\\s*/\\s*cd\\b|\\bci\\s+cd\\b|\\bgithub\\s+actions\\b"), " ci_cd ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\brestful\\s+web\\s+services?\\b|\\brestful\\s+services?\\b|\\brestful\\s+apis?\\b|\\brest\\s+services?\\b|\\brest\\s+apis?\\b"), " rest_api ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bproblem[-\\s]+solving\\b"), " problem_solving ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\btroubleshoot(?:ing)?\\b"), " debugging ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bmachine\\s+learning\\b"), " machine_learning ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bdeep\\s+learning\\b"), " deep_learning ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bnatural\\s+language\\s+processing\\b"), " nlp ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bcomputer\\s+vision\\b|\\bopencv\\b"), " computer_vision ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bnode\\.?\\s*js\\b|\\bnodejs\\b"), " node.js ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bexpress\\.?\\s*js\\b|\\bexpressjs\\b"), " express.js ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\breact\\.?\\s*js\\b|\\breactjs\\b"), " react ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bangular\\s*js\\b"), " angular ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bscikit[-\\s]*learn\\b|\\bsklearn\\b"), " scikit-learn ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bvisual\\s+studio\\s+code\\b|\\bvs\\s*code\\b|\\bvscode\\b"), " vs_code ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bamazon\\s+web\\s+services\\b"), " aws ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bjava\\s+database\\s+connectivity\\b"), " jdbc ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bhibernate\\s+orm\\b"), " hibernate ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bapache\\s+maven\\b"), " maven ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\bjunit\\s*[45]?\\b"), " junit ");
        PHRASE_SYNONYMS.put(Pattern.compile("\\basp\\.net(?:\\s+core)?\\b|\\bdotnet\\b"), " .net ");
    }

    /**
     * Cleans raw extracted text while preserving readable line breaks and technical syntax.
     *
     * @param rawText raw resume or job description text
     * @return cleaned, readable text
     */
    public String cleanText(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return "";
        }

        String normalized = rawText
                .replace("\r\n", "\n")
                .replace("\r", "\n");

        normalized = ZERO_WIDTH_CHARS.matcher(normalized).replaceAll(" ");
        normalized = CONTROL_CHARS.matcher(normalized).replaceAll(" ");
        normalized = BULLET_CHARS.matcher(normalized).replaceAll(" ");
        normalized = DASH_VARIANTS.matcher(normalized).replaceAll("-");

        String[] lines = normalized.split("\n", -1);
        StringBuilder cleaned = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            String line = HORIZONTAL_WHITESPACE.matcher(lines[i]).replaceAll(" ").trim();
            cleaned.append(line);
            if (i < lines.length - 1) {
                cleaned.append('\n');
            }
        }

        return MULTIPLE_NEWLINES.matcher(cleaned.toString()).replaceAll("\n\n").trim();
    }

    /**
     * Normalizes text for case-insensitive matching while preserving technical symbols
     * (+, #, ., -, /) that distinguish terms like C++, C#, .NET, Node.js, and CI/CD.
     *
     * @param text raw or cleaned text
     * @return lowercase normalized text with single spaces
     */
    public String normalizeForMatching(String text) {
        String cleaned = cleanText(text);
        if (cleaned.isEmpty()) {
            return "";
        }
        return cleaned
                .toLowerCase(Locale.ROOT)
                .replace('\n', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }

    /**
     * Normalizes technical multi-word phrases and synonyms into canonical tokens for TF-IDF comparison.
     */
    public String normalizeSynonyms(String text) {
        String normalized = normalizeForMatching(text);
        if (normalized.isEmpty()) {
            return "";
        }
        String result = normalized;
        for (Map.Entry<Pattern, String> entry : PHRASE_SYNONYMS.entrySet()) {
            result = entry.getKey().matcher(result).replaceAll(entry.getValue());
        }
        return result.replaceAll("\\s+", " ").trim();
    }

    /**
     * Counts whitespace-delimited words in the provided text.
     */
    public int countWords(String text) {
        String cleaned = cleanText(text);
        if (cleaned.isEmpty()) {
            return 0;
        }
        return (int) Arrays.stream(cleaned.split("\\s+"))
                .filter(token -> !token.isBlank())
                .count();
    }
}
