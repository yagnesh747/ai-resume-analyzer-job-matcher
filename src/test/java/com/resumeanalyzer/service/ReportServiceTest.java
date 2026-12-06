package com.resumeanalyzer.service;

import com.resumeanalyzer.dto.InferredSkillEvidence;
import com.resumeanalyzer.dto.MatchedSkillEvidence;
import com.resumeanalyzer.dto.ReportRequest;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReportServiceTest {

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        reportService = new ReportService();
    }

    @Test
    void generatesMultiPagePdfWithLongUrlWrappingAndPageNumbers() throws Exception {
        String longUrl = "https://github.com/yagnesh747/very-long-repository-url-for-java-spring-boot-resume-analyzer-and-job-matcher/blob/main/src/main/java/com/resumeanalyzer/ResumeAnalyzerApplication.java";

        ReportRequest request = new ReportRequest(
                "Senior Java Backend Developer",
                "2026-12-06 17:35:00 IST",
                65.0,
                70.0,
                53.33,
                10,
                7,
                1,
                List.of("Java", "SQL", "Git", "HTML", "CSS", "OOP", "Maven"),
                List.of("Java", "SQL", "Git", "HTML", "CSS", "OOP"),
                List.of("Maven"),
                List.of(
                        new MatchedSkillEvidence("Java", "Programming Languages", "Projects", "EXPLICIT",
                                "Built Java service documented at " + longUrl),
                        new MatchedSkillEvidence("Maven", "Tools", "Manual Review", "USER_CONFIRMED",
                                "Manually confirmed by user during skill review.")
                ),
                List.of(
                        new InferredSkillEvidence("Spring Framework", "Web & Backend Development",
                                "Spring Boot", "Projects", "Spring Boot prototype", "Inferred from Spring Boot.")
                ),
                List.of("Hibernate", "JDBC"),
                List.of("java", "sql", "git", "oop"),
                List.of("java", "spring_boot", "hibernate", "jdbc"),
                List.of(
                        "Explicit strengths detected on Java and OOP.",
                        "Not detected in supplied resume text: Hibernate, JDBC.",
                        "Additional detail line to verify clean pagination across pages: " + "experience ".repeat(80)
                ),
                "Combined Score = (Skill Match x 0.70) + (TF-IDF x 0.30)",
                "Career-support indicator only.",
                "test-signature"
        );

        byte[] pdfBytes = reportService.generatePdfReport(request);
        assertTrue(pdfBytes.length > 1000);

        try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
            int pages = doc.getNumberOfPages();
            assertTrue(pages >= 2, "Expected multi-page PDF with verbose content, pages: " + pages);

            String fullText = new PDFTextStripper().getText(doc);
            assertTrue(fullText.contains("Senior Java Backend Developer"));
            assertTrue(fullText.contains("Page 1 of " + pages));
            assertTrue(fullText.contains("Page " + pages + " of " + pages));
            assertTrue(fullText.contains("3. Explicitly Matched Skills & Supporting Resume Evidence"));
            assertTrue(fullText.contains("4. Manually Confirmed Skills"));
            assertTrue(fullText.contains("5. Inferred Skills"));
            assertTrue(fullText.contains("ResumeAnalyzerApplication.java"));
        }
    }
}

