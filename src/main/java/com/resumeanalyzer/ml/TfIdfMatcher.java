package com.resumeanalyzer.ml;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Calculates TF-IDF vectors and Cosine Similarity between normalized resume text and job description text.
 * Uses synonym-normalized, stemmed tokens with sublinear TF and smooth IDF.
 */
@Component
public class TfIdfMatcher {

    private final KeywordExtractor keywordExtractor;
    private final CosineSimilarity cosineSimilarity;

    public TfIdfMatcher(KeywordExtractor keywordExtractor, CosineSimilarity cosineSimilarity) {
        this.keywordExtractor = keywordExtractor;
        this.cosineSimilarity = cosineSimilarity;
    }

    /**
     * Calculates the TF-IDF cosine similarity percentage [0.0, 100.0] between resume and job description.
     */
    public double calculateSimilarityPercentage(String resumeText, String jobDescription) {
        List<String> resumeTokens = keywordExtractor.tokenizeForTfIdf(resumeText);
        List<String> jobTokens = keywordExtractor.tokenizeForTfIdf(jobDescription);

        if (resumeTokens.isEmpty() || jobTokens.isEmpty()) {
            return 0.0;
        }

        Set<String> vocabulary = new LinkedHashSet<>();
        vocabulary.addAll(resumeTokens);
        vocabulary.addAll(jobTokens);

        if (vocabulary.isEmpty()) {
            return 0.0;
        }

        Map<String, Integer> resumeCounts = countFrequencies(resumeTokens);
        Map<String, Integer> jobCounts = countFrequencies(jobTokens);

        int vocabSize = vocabulary.size();
        double[] resumeVector = new double[vocabSize];
        double[] jobVector = new double[vocabSize];

        int numDocs = 2;
        int idx = 0;
        for (String term : vocabulary) {
            int resCount = resumeCounts.getOrDefault(term, 0);
            int jobCount = jobCounts.getOrDefault(term, 0);

            int df = (resCount > 0 ? 1 : 0) + (jobCount > 0 ? 1 : 0);
            double idf = Math.log((1.0 + numDocs) / (1.0 + df)) + 1.0;

            double resTf = resCount > 0 ? (1.0 + Math.log(resCount)) : 0.0;
            double jobTf = jobCount > 0 ? (1.0 + Math.log(jobCount)) : 0.0;

            resumeVector[idx] = resTf * idf;
            jobVector[idx] = jobTf * idf;
            idx++;
        }

        double cosine = cosineSimilarity.compute(resumeVector, jobVector);
        return roundTwoDecimals(cosine * 100.0);
    }

    private Map<String, Integer> countFrequencies(List<String> tokens) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String token : tokens) {
            counts.merge(token, 1, Integer::sum);
        }
        return counts;
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
