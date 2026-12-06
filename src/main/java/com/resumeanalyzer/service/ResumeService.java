package com.resumeanalyzer.service;

import com.resumeanalyzer.dto.ResumeUploadResponse;
import com.resumeanalyzer.exception.ValidationException;
import com.resumeanalyzer.ml.KeywordExtractor;
import com.resumeanalyzer.ml.SkillExtractor;
import com.resumeanalyzer.parser.DocxParser;
import com.resumeanalyzer.parser.PdfParser;
import com.resumeanalyzer.preprocessing.TextPreprocessor;
import com.resumeanalyzer.validation.FileValidator;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Handles in-memory resume upload validation, text extraction, preprocessing, and skill/keyword detection.
 * Uploaded resume bytes and extracted texts are never stored on disk.
 */
@Service
public class ResumeService {

    private final FileValidator fileValidator;
    private final PdfParser pdfParser;
    private final DocxParser docxParser;
    private final TextPreprocessor textPreprocessor;
    private final SkillExtractor skillExtractor;
    private final KeywordExtractor keywordExtractor;

    public ResumeService(
            FileValidator fileValidator,
            PdfParser pdfParser,
            DocxParser docxParser,
            TextPreprocessor textPreprocessor,
            SkillExtractor skillExtractor,
            KeywordExtractor keywordExtractor
    ) {
        this.fileValidator = fileValidator;
        this.pdfParser = pdfParser;
        this.docxParser = docxParser;
        this.textPreprocessor = textPreprocessor;
        this.skillExtractor = skillExtractor;
        this.keywordExtractor = keywordExtractor;
    }

    /**
     * Validates and extracts text from an uploaded PDF or DOCX file purely in memory.
     */
    public ResumeUploadResponse processUploadedResume(MultipartFile file) {
        FileValidator.FileType fileType = fileValidator.validate(file);
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new ValidationException("Unable to read uploaded file stream.");
        }

        String rawExtracted = switch (fileType) {
            case PDF -> pdfParser.extractText(bytes);
            case DOCX -> docxParser.extractText(bytes);
        };

        String filename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "resume." + fileType.name().toLowerCase();
        return buildResponse(filename, fileType.name(), file.getSize(), rawExtracted,
                "Text extracted successfully in memory. Review and edit if needed before matching.");
    }

    /**
     * Processes manually pasted or user-edited resume text.
     */
    public ResumeUploadResponse processManualResumeText(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            throw new ValidationException("Resume text cannot be empty. Please paste your resume text or upload a file.");
        }
        String cleaned = textPreprocessor.cleanText(rawText);
        if (textPreprocessor.countWords(cleaned) < 3) {
            throw new ValidationException("Resume text is too short. Please provide meaningful resume content.");
        }
        return buildResponse("manual-input.txt", "TEXT", cleaned.length(), cleaned,
                "Resume text processed successfully.");
    }

    private ResumeUploadResponse buildResponse(
            String filename,
            String fileType,
            long fileSizeBytes,
            String rawText,
            String statusMessage
    ) {
        String cleanedText = textPreprocessor.cleanText(rawText);
        String preprocessedText = textPreprocessor.normalizeForMatching(cleanedText);
        List<String> detectedSkills = skillExtractor.extractSkills(cleanedText);
        Map<String, List<String>> categorizedSkills = skillExtractor.categorizeSkills(detectedSkills);
        List<String> keywords = keywordExtractor.extractTopKeywords(cleanedText, 20);
        int charCount = cleanedText.length();
        int wordCount = textPreprocessor.countWords(cleanedText);

        return new ResumeUploadResponse(
                filename,
                fileType,
                fileSizeBytes,
                cleanedText,
                preprocessedText,
                detectedSkills,
                categorizedSkills,
                keywords,
                charCount,
                wordCount,
                "EXTRACTED",
                statusMessage
        );
    }
}

