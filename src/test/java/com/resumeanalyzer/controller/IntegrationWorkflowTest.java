package com.resumeanalyzer.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class IntegrationWorkflowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void allDashboardPagesRenderSuccessfully() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("index"));
        mockMvc.perform(get("/analyze")).andExpect(status().isOk()).andExpect(view().name("analyze"));
        mockMvc.perform(get("/results")).andExpect(status().isOk()).andExpect(view().name("results"));
        mockMvc.perform(get("/about")).andExpect(status().isOk()).andExpect(view().name("about"));
    }

    @Test
    void successfulPdfUploadExtractsTextAndSkills() throws Exception {
        byte[] pdfBytes = buildSamplePdfBytes(
                "Candidate: Aarav Sharma",
                "Skills: Java, Spring Boot, REST APIs, PostgreSQL, Docker"
        );
        MockMultipartFile file = new MockMultipartFile("file", "candidate.pdf", "application/pdf", pdfBytes);

        mockMvc.perform(multipart("/api/resume/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filename").value("candidate.pdf"))
                .andExpect(jsonPath("$.fileType").value("PDF"))
                .andExpect(jsonPath("$.status").value("EXTRACTED"))
                .andExpect(jsonPath("$.detectedSkills").isArray())
                .andExpect(jsonPath("$.detectedSkills[0]").value("Java"));
    }

    @Test
    void invalidUploadReturnsStructuredError() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "bad.txt", "text/plain", "Plain text".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/resume/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void emptyJobDescriptionReturnsValidationError() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "jobTitle", "Java Developer",
                "jobDescription", "   "
        ));

        mockMvc.perform(post("/api/job/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void endToEndAnalysisWithReviewCorrectionAndPdfReportDownload() throws Exception {
        String analyzePayload = objectMapper.writeValueAsString(Map.of(
                "jobTitle", "Java Backend Developer",
                "jobDescription", "We need Java, Spring Boot, REST APIs, PostgreSQL, and Docker.",
                "resumeText", "Built microservices with Java, Spring Boot, and PostgreSQL.",
                "customResumeSkills", List.of("Java", "Spring Boot", "PostgreSQL", "REST APIs")
        ));

        MvcResult analyzeResult = mockMvc.perform(post("/api/matching/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(analyzePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobTitle").value("Java Backend Developer"))
                .andExpect(jsonPath("$.skillMatchScore").value(80.0))
                .andExpect(jsonPath("$.matchedSkillCount").value(4))
                .andExpect(jsonPath("$.totalJobSkills").value(5))
                .andExpect(jsonPath("$.skillsNotDetected[0]").value("Docker"))
                .andReturn();

        String analysisJson = analyzeResult.getResponse().getContentAsString();
        JsonNode node = objectMapper.readTree(analysisJson);
        assertTrue(node.get("combinedScore").asDouble() > 50.0);

        MvcResult pdfResult = mockMvc.perform(post("/api/report/download")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(analysisJson))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PDF_VALUE))
                .andReturn();

        byte[] pdfBytes = pdfResult.getResponse().getContentAsByteArray();
        assertTrue(pdfBytes.length > 500);

        try (PDDocument downloadedDoc = Loader.loadPDF(pdfBytes)) {
            String pdfText = new PDFTextStripper().getText(downloadedDoc);
            assertTrue(pdfText.contains("AI Resume Analyzer and Job Matcher"));
            assertTrue(pdfText.contains("Java Backend Developer"));
            assertTrue(pdfText.contains("Total Unique JD Skills: 5"));
            assertTrue(pdfText.contains("Not detected in supplied resume text: Docker"));
        }
    }

    @Test
    void docxUploadAndExactJobTitlePreservationWithJavaJdValidation() throws Exception {
        byte[] docxBytes = buildSampleDocxBytes(
                "Aarav Sharma",
                "TECHNICAL SKILLS",
                "Languages: Java, SQL, JavaScript, HTML, CSS",
                "Concepts: OOP, DSA, Debugging",
                "Tools: Git, GitHub"
        );
        MockMultipartFile docxFile = new MockMultipartFile(
                "file",
                "candidate.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                docxBytes
        );

        MvcResult uploadRes = mockMvc.perform(multipart("/api/resume/upload").file(docxFile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileType").value("DOCX"))
                .andExpect(jsonPath("$.status").value("EXTRACTED"))
                .andExpect(jsonPath("$.detectedSkills.length()").value(10))
                .andReturn();

        String extractedText = objectMapper.readTree(uploadRes.getResponse().getContentAsString())
                .get("extractedText").asText();

        String exactJobTitle = "Graduate Java Developer - Backend & Databases";
        String javaJd = """
                Looking for Java, Core Java, OOP, DSA, SQL, MySQL, HTML, CSS, JS,
                Spring Boot, RESTful Services, JDBC, Hibernate, Git, GitHub, Maven, JUnit,
                Problem-solving, and Debugging.
                """;

        String valPayload = objectMapper.writeValueAsString(Map.of(
                "jobTitle", exactJobTitle,
                "jobDescription", javaJd
        ));
        mockMvc.perform(post("/api/job/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobTitle").value(exactJobTitle))
                .andExpect(jsonPath("$.identifiedSkills.length()").value(18));

        String matchPayload = objectMapper.writeValueAsString(Map.of(
                "jobTitle", exactJobTitle,
                "jobDescription", javaJd,
                "resumeText", extractedText
        ));
        MvcResult matchRes = mockMvc.perform(post("/api/matching/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobTitle").value(exactJobTitle))
                .andExpect(jsonPath("$.totalJobSkills").value(18))
                .andExpect(jsonPath("$.matchedSkillCount").value(10))
                .andExpect(jsonPath("$.inferredSkillCount").value(0))
                .andReturn();

        JsonNode matchNode = objectMapper.readTree(matchRes.getResponse().getContentAsString());
        assertEquals(55.56, matchNode.get("skillMatchScore").asDouble());

        MvcResult pdfRes = mockMvc.perform(post("/api/report/download")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchRes.getResponse().getContentAsString()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PDF_VALUE))
                .andReturn();

        try (PDDocument pdfDoc = Loader.loadPDF(pdfRes.getResponse().getContentAsByteArray())) {
            String pdfText = new PDFTextStripper().getText(pdfDoc);
            assertTrue(pdfText.contains(exactJobTitle));
            assertTrue(pdfText.contains("Total Unique JD Skills: 18"));
            assertTrue(pdfText.contains("Explicitly Matched: 10"));
            assertTrue(pdfText.contains("Page 1 of "));
            assertTrue(pdfText.contains("Not detected in supplied resume text:"));
            assertTrue(pdfText.contains("Spring Boot"));
            assertTrue(pdfText.contains("Hibernate"));
            assertTrue(pdfText.contains("Maven"));
            assertTrue(pdfText.contains("JUnit"));
        }
    }

    @Test
    void multipleResumeUploadsInSameSessionHaveZeroStateLeakageAndProduceAccuratePdf() throws Exception {
        MockHttpSession session = new MockHttpSession();

        // Upload 1: Full-featured Java developer PDF
        byte[] firstPdf = buildSamplePdfBytes(
                "TECHNICAL SKILLS",
                "Java, Spring Boot, REST APIs, MySQL, Hibernate, Maven, JDBC, JUnit"
        );
        MockMultipartFile firstFile = new MockMultipartFile("file", "first-resume.pdf", "application/pdf", firstPdf);
        MvcResult firstUpload = mockMvc.perform(multipart("/api/resume/upload").file(firstFile).session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filename").value("first-resume.pdf"))
                .andReturn();
        String firstText = objectMapper.readTree(firstUpload.getResponse().getContentAsString()).get("extractedText").asText();
        assertTrue(firstText.contains("Spring Boot"));

        // Upload 2 (same session): Resume WITHOUT Spring Boot, REST APIs, MySQL, Hibernate, Maven, JDBC, JUnit
        byte[] secondPdf = buildSamplePdfBytes(
                "TECHNICAL SKILLS",
                "Languages: Java, SQL, JavaScript, HTML, CSS",
                "Core: OOP, DSA, Debugging, Git, GitHub"
        );
        MockMultipartFile secondFile = new MockMultipartFile("file", "actual-resume.pdf", "application/pdf", secondPdf);
        MvcResult secondUpload = mockMvc.perform(multipart("/api/resume/upload").file(secondFile).session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filename").value("actual-resume.pdf"))
                .andExpect(jsonPath("$.detectedSkills.length()").value(10))
                .andReturn();
        String secondText = objectMapper.readTree(secondUpload.getResponse().getContentAsString()).get("extractedText").asText();
        assertFalse(secondText.contains("Spring Boot"));

        String javaJd = """
                Requirements: Core Java, Java, OOP, DSA, SQL, MySQL, HTML, CSS, JavaScript,
                Spring Boot, REST APIs, JDBC, Hibernate, Git, GitHub, Maven, JUnit, Problem-solving, Debugging.
                """;
        String analyzePayload = objectMapper.writeValueAsString(Map.of(
                "jobTitle", "Java Developer",
                "jobDescription", javaJd,
                "resumeText", secondText
        ));

        MvcResult matchRes = mockMvc.perform(post("/api/matching/analyze").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(analyzePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalJobSkills").value(18))
                .andExpect(jsonPath("$.matchedSkillCount").value(10))
                .andExpect(jsonPath("$.explicitlyMatchedSkills.length()").value(10))
                .andExpect(jsonPath("$.manuallyConfirmedSkills.length()").value(0))
                .andExpect(jsonPath("$.inferredSkillCount").value(0))
                .andReturn();

        MvcResult pdfRes = mockMvc.perform(post("/api/report/download").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchRes.getResponse().getContentAsString()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PDF_VALUE))
                .andReturn();

        try (PDDocument pdfDoc = Loader.loadPDF(pdfRes.getResponse().getContentAsByteArray())) {
            String pdfText = new PDFTextStripper().getText(pdfDoc);
            assertTrue(pdfText.contains("3. Explicitly Matched Skills & Supporting Resume Evidence"));
            assertTrue(pdfText.contains("4. Manually Confirmed Skills"));
            assertTrue(pdfText.contains("5. Inferred Skills"));
            assertTrue(pdfText.contains("6. Skills & Keywords Not Detected in Supplied Resume Text"));
            assertTrue(pdfText.contains("Page 1 of " + pdfDoc.getNumberOfPages()));
            // Confirm Spring Boot never appears as an explicit evidence quote
            assertFalse(pdfText.contains("- Spring Boot ["));
            assertFalse(pdfText.contains("- Hibernate ["));
            assertFalse(pdfText.contains("- Maven ["));
        }
    }

    @Test
    void tamperedReportPayloadIsRejectedWithBadRequest() throws Exception {
        String analyzePayload = objectMapper.writeValueAsString(Map.of(
                "jobTitle", "Java Developer",
                "jobDescription", "Need Java, Spring Boot, Hibernate, Maven.",
                "resumeText", "Experienced in Java only."
        ));

        MvcResult analyzeRes = mockMvc.perform(post("/api/matching/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(analyzePayload))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode original = objectMapper.readTree(analyzeRes.getResponse().getContentAsString());
        ((com.fasterxml.jackson.databind.node.ObjectNode) original).put("combinedScore", 99.9);
        String tamperedJson = objectMapper.writeValueAsString(original);

        mockMvc.perform(post("/api/report/download")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tamperedJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void securityHeadersAndDtoSizeLimitsAreEnforced() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().exists("Content-Security-Policy"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"));

        String oversizedTitlePayload = objectMapper.writeValueAsString(Map.of(
                "jobTitle", "J".repeat(250),
                "jobDescription", "Need Java and Spring Boot developer."
        ));
        mockMvc.perform(post("/api/job/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(oversizedTitlePayload))
                .andExpect(status().isBadRequest());
    }

    @Test
    void multiColumnPdfResumeWithLongUrlExtractsCleanlyAndGeneratesValidPdf() throws Exception {
        byte[] twoColumnPdf = buildTwoColumnPdfBytes();
        MockMultipartFile file = new MockMultipartFile("file", "multicolumn.pdf", "application/pdf", twoColumnPdf);

        MvcResult uploadRes = mockMvc.perform(multipart("/api/resume/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileType").value("PDF"))
                .andReturn();

        String extractedText = objectMapper.readTree(uploadRes.getResponse().getContentAsString())
                .get("extractedText").asText();
        assertTrue(extractedText.contains("Java"));
        assertTrue(extractedText.contains("PostgreSQL"));
        assertTrue(extractedText.contains("https://github.com/"));

        String analyzePayload = objectMapper.writeValueAsString(Map.of(
                "jobTitle", "Backend Engineer",
                "jobDescription", "Looking for Java, PostgreSQL, Spring Boot, and Git.",
                "resumeText", extractedText
        ));

        MvcResult analyzeRes = mockMvc.perform(post("/api/matching/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(analyzePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.explicitlyMatchedSkills").isArray())
                .andReturn();

        MvcResult pdfRes = mockMvc.perform(post("/api/report/download")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(analyzeRes.getResponse().getContentAsString()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PDF_VALUE))
                .andReturn();

        try (PDDocument downloaded = Loader.loadPDF(pdfRes.getResponse().getContentAsByteArray())) {
            String pdfText = new PDFTextStripper().getText(downloaded);
            assertTrue(pdfText.contains("Backend Engineer"));
            assertTrue(pdfText.contains("Spring Boot"));
        }
    }

    private byte[] buildTwoColumnPdfBytes() throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                // Left column
                cs.beginText();
                cs.setFont(font, 10);
                cs.newLineAtOffset(40, 720);
                cs.showText("TECHNICAL SKILLS");
                cs.newLineAtOffset(0, -16);
                cs.showText("Java, SQL, Git");
                cs.newLineAtOffset(0, -16);
                cs.showText("Portfolio: https://github.com/yagnesh747/very-long-portfolio-repository-example-url-without-spaces");
                cs.endText();

                // Right column
                cs.beginText();
                cs.setFont(font, 10);
                cs.newLineAtOffset(320, 720);
                cs.showText("PROJECTS");
                cs.newLineAtOffset(0, -16);
                cs.showText("Built analytics backend with PostgreSQL.");
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private byte[] buildSampleDocxBytes(String... paragraphs) throws Exception {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            for (String text : paragraphs) {
                XWPFParagraph p = doc.createParagraph();
                p.createRun().setText(text);
            }
            doc.write(out);
            return out.toByteArray();
        }
    }

    private byte[] buildSamplePdfBytes(String... lines) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                cs.newLineAtOffset(50, 720);
                for (String line : lines) {
                    cs.showText(line);
                    cs.newLineAtOffset(0, -16);
                }
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    @Test
    void vercelCorsPreflightAndRuntimeEnvJsWorkCleanly() throws Exception {
        mockMvc.perform(get("/js/env.js"))
                .andExpect(status().isOk());

        mockMvc.perform(options("/api/matching/analyze")
                        .header("Origin", "https://ai-resume-analyzer-job-matcher-hlnj.vercel.app")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin",
                        "https://ai-resume-analyzer-job-matcher-hlnj.vercel.app"));
    }
}
