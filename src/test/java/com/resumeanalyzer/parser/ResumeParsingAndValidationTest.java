package com.resumeanalyzer.parser;

import com.resumeanalyzer.exception.FileParsingException;
import com.resumeanalyzer.exception.InvalidFileException;
import com.resumeanalyzer.validation.FileValidator;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ResumeParsingAndValidationTest {

    private FileValidator fileValidator;
    private PdfParser pdfParser;
    private DocxParser docxParser;

    @BeforeEach
    void setUp() {
        fileValidator = new FileValidator();
        pdfParser = new PdfParser();
        docxParser = new DocxParser();
    }

    @Test
    void validMultiPagePdfExtractsReadableText() throws Exception {
        byte[] pdfBytes = createPdfBytes(
                "Aarav Sharma - Java Backend Developer\nSkills: Java, Spring Boot, SQL",
                "Experience: Built REST APIs with PostgreSQL and Docker on AWS."
        );
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", pdfBytes);

        assertEquals(FileValidator.FileType.PDF, fileValidator.validate(file));
        String extracted = pdfParser.extractText(pdfBytes);

        assertTrue(extracted.contains("Java Backend Developer"));
        assertTrue(extracted.contains("Spring Boot"));
        assertTrue(extracted.contains("PostgreSQL"));
    }

    @Test
    void validDocxWithParagraphsAndTablesExtractsAllText() throws Exception {
        byte[] docxBytes = createDocxBytes(
                "Meera Nair - Python Developer",
                new String[][]{
                        {"Programming", "Python, SQL, C++"},
                        {"AI/ML", "Pandas, NumPy, Scikit-learn"}
                }
        );
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "resume.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                docxBytes
        );

        assertEquals(FileValidator.FileType.DOCX, fileValidator.validate(file));
        String extracted = docxParser.extractText(docxBytes);

        assertTrue(extracted.contains("Meera Nair"));
        assertTrue(extracted.contains("Python"));
        assertTrue(extracted.contains("Scikit-learn"));
    }

    @Test
    void emptyPdfFileIsRejected() {
        MockMultipartFile emptyFile = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);
        assertThrows(InvalidFileException.class, () -> fileValidator.validate(emptyFile));
    }

    @Test
    void pdfWithBlankPageThrowsFileParsingException() throws Exception {
        byte[] blankPdf = createBlankPdfBytes(false);
        FileParsingException ex = assertThrows(FileParsingException.class, () -> pdfParser.extractText(blankPdf));
        assertTrue(ex.getMessage().toLowerCase().contains("no extractable text"));
    }

    @Test
    void scannedPdfWithGraphicsOnlyThrowsClearError() throws Exception {
        byte[] scannedLikePdf = createBlankPdfBytes(true);
        FileParsingException ex = assertThrows(FileParsingException.class, () -> pdfParser.extractText(scannedLikePdf));
        assertTrue(ex.getMessage().toLowerCase().contains("scanned"));
    }

    @Test
    void emptyDocxWithNoTextThrowsFileParsingException() throws Exception {
        byte[] emptyDocx = createDocxBytes("   ", null);
        FileParsingException ex = assertThrows(FileParsingException.class, () -> docxParser.extractText(emptyDocx));
        assertTrue(ex.getMessage().toLowerCase().contains("empty"));
    }

    @Test
    void corruptedPdfThrowsFileParsingException() {
        byte[] corrupted = "%PDF-1.4 corrupted-garbage-bytes-12345".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "corrupt.pdf", "application/pdf", corrupted);

        assertEquals(FileValidator.FileType.PDF, fileValidator.validate(file));
        assertThrows(FileParsingException.class, () -> pdfParser.extractText(corrupted));
    }

    @Test
    void passwordProtectedPdfThrowsClearError() throws Exception {
        byte[] encryptedPdf = createEncryptedPdfBytes("Confidential Resume Content");
        FileParsingException ex = assertThrows(FileParsingException.class, () -> pdfParser.extractText(encryptedPdf));
        assertTrue(ex.getMessage().toLowerCase().contains("password-protected"));
    }

    @Test
    void unsupportedFormatIsRejected() {
        MockMultipartFile txtFile = new MockMultipartFile(
                "file", "resume.txt", "text/plain", "Java Developer".getBytes(StandardCharsets.UTF_8)
        );
        InvalidFileException ex = assertThrows(InvalidFileException.class, () -> fileValidator.validate(txtFile));
        assertTrue(ex.getMessage().toLowerCase().contains("unsupported"));
    }

    @Test
    void spoofedPdfSignatureIsRejected() {
        MockMultipartFile fakePdf = new MockMultipartFile(
                "file", "fake.pdf", "application/pdf", "Not actually a PDF".getBytes(StandardCharsets.UTF_8)
        );
        assertThrows(InvalidFileException.class, () -> fileValidator.validate(fakePdf));
    }

    @Test
    void oversizedFileExceeding5MbIsRejected() {
        byte[] oversized = new byte[(5 * 1024 * 1024) + 1024];
        oversized[0] = '%';
        oversized[1] = 'P';
        oversized[2] = 'D';
        oversized[3] = 'F';
        oversized[4] = '-';
        MockMultipartFile largeFile = new MockMultipartFile("file", "huge.pdf", "application/pdf", oversized);

        InvalidFileException ex = assertThrows(InvalidFileException.class, () -> fileValidator.validate(largeFile));
        assertTrue(ex.getMessage().contains("5 MB"));
    }

    private byte[] createPdfBytes(String... pageTexts) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (String pageText : pageTexts) {
                PDPage page = new PDPage();
                doc.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.beginText();
                    cs.setFont(font, 11);
                    cs.newLineAtOffset(50, 720);
                    for (String line : pageText.split("\\n")) {
                        cs.showText(line);
                        cs.newLineAtOffset(0, -16);
                    }
                    cs.endText();
                }
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private byte[] createDocxBytes(String paragraphText, String[][] tableRows) throws Exception {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (paragraphText != null) {
                XWPFParagraph p = doc.createParagraph();
                p.createRun().setText(paragraphText);
            }
            if (tableRows != null && tableRows.length > 0) {
                XWPFTable table = doc.createTable(tableRows.length, tableRows[0].length);
                for (int r = 0; r < tableRows.length; r++) {
                    XWPFTableRow row = table.getRow(r);
                    for (int c = 0; c < tableRows[r].length; c++) {
                        row.getCell(c).setText(tableRows[r][c]);
                    }
                }
            }
            doc.write(out);
            return out.toByteArray();
        }
    }

    private byte[] createBlankPdfBytes(boolean drawVectorBox) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            if (drawVectorBox) {
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.setNonStrokingColor(Color.LIGHT_GRAY);
                    cs.addRect(50, 600, 200, 100);
                    cs.fill();
                }
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private byte[] createEncryptedPdfBytes(String text) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                cs.newLineAtOffset(50, 720);
                cs.showText(text);
                cs.endText();
            }
            AccessPermission ap = new AccessPermission();
            StandardProtectionPolicy spp = new StandardProtectionPolicy("owner123", "user123", ap);
            spp.setEncryptionKeyLength(128);
            doc.protect(spp);
            doc.save(out);
            return out.toByteArray();
        }
    }
}
