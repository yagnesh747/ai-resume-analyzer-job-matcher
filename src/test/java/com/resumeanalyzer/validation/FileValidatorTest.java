package com.resumeanalyzer.validation;

import com.resumeanalyzer.exception.InvalidFileException;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class FileValidatorTest {

    private FileValidator fileValidator;

    @BeforeEach
    void setUp() {
        fileValidator = new FileValidator();
    }

    @Test
    void plainZipRenamedToDocxIsRejectedByOoxmlValidation() throws Exception {
        byte[] plainZipBytes;
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             ZipOutputStream zos = new ZipOutputStream(out)) {
            zos.putNextEntry(new ZipEntry("notes.txt"));
            zos.write("Not an OOXML Word file".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
            zos.finish();
            plainZipBytes = out.toByteArray();
        }

        MockMultipartFile fakeDocx = new MockMultipartFile(
                "file",
                "spoofed.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                plainZipBytes
        );

        InvalidFileException ex = assertThrows(InvalidFileException.class, () -> fileValidator.validate(fakeDocx));
        assertTrue(ex.getMessage().contains("OOXML"));
    }

    @Test
    void genuineDocxPassesOoxmlValidation() throws Exception {
        byte[] validDocxBytes;
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.createParagraph().createRun().setText("Java Developer Resume");
            doc.write(out);
            validDocxBytes = out.toByteArray();
        }

        MockMultipartFile validDocx = new MockMultipartFile(
                "file", "RESUME.DOCX", "application/octet-stream", validDocxBytes
        );
        assertEquals(FileValidator.FileType.DOCX, fileValidator.validate(validDocx));
    }

    @Test
    void extractExtensionHandlesMixedCaseAndMissingExtension() {
        assertEquals("pdf", FileValidator.extractExtension("Resume.Final.PDF"));
        assertEquals("", FileValidator.extractExtension("noextension"));
        assertEquals("", FileValidator.extractExtension(null));
    }
}

