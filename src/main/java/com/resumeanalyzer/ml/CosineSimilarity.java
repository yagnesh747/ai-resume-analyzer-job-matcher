package com.resumeanalyzer.ml;

import org.springframework.stereotype.Component;

/**
 * Computes cosine similarity between two numeric TF-IDF vectors safely.
 */
@Component
public class CosineSimilarity {

    /**
     * Computes cosine similarity in the range [0.0, 1.0].
     * Returns 0.0 for null, empty, mismatched-length, or zero-magnitude vectors.
     */
    public double compute(double[] vectorA, double[] vectorB) {
        if (vectorA == null || vectorB == null || vectorA.length == 0 || vectorA.length != vectorB.length) {
            return 0.0;
        }

        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int i = 0; i < vectorA.length; i++) {
            double a = vectorA[i];
            double b = vectorB[i];
            dotProduct += a * b;
            normA += a * a;
            normB += b * b;
        }

        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }

        double similarity = dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
        return Math.max(0.0, Math.min(1.0, similarity));
    }
}

