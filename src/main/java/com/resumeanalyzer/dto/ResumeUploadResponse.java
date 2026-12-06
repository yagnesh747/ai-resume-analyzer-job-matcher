package com.resumeanalyzer.dto;

import java.util.List;
import java.util.Map;

/**
 * Response returned after uploading a resume file or submitting manual resume text.
 */
public record ResumeUploadResponse(
        String filename,
        String fileType,
        long fileSizeBytes,
        String extractedText,
        String preprocessedText,
        List<String> detectedSkills,
        Map<String, List<String>> categorizedSkills,
        List<String> resumeKeywords,
        int characterCount,
        int wordCount,
        String status,
        String message
) {
}

