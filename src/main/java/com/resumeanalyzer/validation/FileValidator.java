package com.resumeanalyzer.validation;

import com.resumeanalyzer.exception.InvalidFileException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Validates uploaded resume files for size, extension, binary signature, and OOXML archive structure.
 * Never persists files to disk; inspects uploaded bytes in memory only.
 */
@Component
public class FileValidator {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB
    private static final int MAX_ZIP_ENTRIES_INSPECTED = 2000;
    private static final Set<String> SUPPORTED_EXTENSIONS = Set.of("pdf", "docx");

    public enum FileType {
        PDF,
        DOCX
    }

    /**
     * Validates an uploaded MultipartFile and returns its detected FileType.
     */
    public FileType validate(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() == 0) {
            throw new InvalidFileException("Uploaded file is empty. Please upload a non-empty PDF or DOCX resume.");
        }

        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new InvalidFileException(
                    "Uploaded file exceeds the maximum allowed size of 5 MB.",
                    HttpStatus.PAYLOAD_TOO_LARGE
            );
        }

        String originalFilename = file.getOriginalFilename();
        String extension = extractExtension(originalFilename);
        if (!SUPPORTED_EXTENSIONS.contains(extension)) {
            throw new InvalidFileException(
                    "Unsupported file format. Only PDF (.pdf) and DOCX (.docx) files are supported."
            );
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new InvalidFileException("Unable to read uploaded file bytes.");
        }

        return validateBytes(bytes, extension);
    }

    /**
     * Validates raw file bytes against the expected extension signature and OOXML structure.
     */
    public FileType validateBytes(byte[] bytes, String extension) {
        if (bytes == null || bytes.length == 0) {
            throw new InvalidFileException("Uploaded file is empty.");
        }

        if (bytes.length > MAX_FILE_SIZE_BYTES) {
            throw new InvalidFileException(
                    "Uploaded file exceeds the maximum allowed size of 5 MB.",
                    HttpStatus.PAYLOAD_TOO_LARGE
            );
        }

        String normalizedExt = extension == null ? "" : extension.toLowerCase(Locale.ROOT).trim();
        if ("pdf".equals(normalizedExt)) {
            if (!hasPdfSignature(bytes)) {
                throw new InvalidFileException(
                        "Invalid PDF file content. The file header does not match a valid PDF document."
                );
            }
            return FileType.PDF;
        }

        if ("docx".equals(normalizedExt)) {
            if (!hasZipSignature(bytes) || !hasRequiredDocxOoxmlEntries(bytes)) {
                throw new InvalidFileException(
                        "Invalid DOCX file content. Missing required Word OOXML structure ([Content_Types].xml and word/document.xml)."
                );
            }
            return FileType.DOCX;
        }

        throw new InvalidFileException(
                "Unsupported file format. Only PDF (.pdf) and DOCX (.docx) files are supported."
        );
    }

    public static String extractExtension(String filename) {
        if (filename == null || filename.isBlank()) {
            return "";
        }
        int lastDot = filename.lastIndexOf('.');
        if (lastDot < 0 || lastDot == filename.length() - 1) {
            return "";
        }
        return filename.substring(lastDot + 1).toLowerCase(Locale.ROOT).trim();
    }

    private boolean hasPdfSignature(byte[] bytes) {
        int inspectLength = Math.min(bytes.length, 32);
        String header = new String(bytes, 0, inspectLength, StandardCharsets.US_ASCII);
        return header.contains("%PDF-");
    }

    private boolean hasZipSignature(byte[] bytes) {
        if (bytes.length < 4) {
            return false;
        }
        return bytes[0] == 0x50 && bytes[1] == 0x4B
                && ((bytes[2] == 0x03 && bytes[3] == 0x04)
                || (bytes[2] == 0x05 && bytes[3] == 0x06));
    }

    private boolean hasRequiredDocxOoxmlEntries(byte[] bytes) {
        boolean hasContentTypes = false;
        boolean hasWordDocument = false;
        int entryCount = 0;

        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                entryCount++;
                if (entryCount > MAX_ZIP_ENTRIES_INSPECTED) {
                    return false;
                }
                String name = entry.getName();
                if (name != null) {
                    String normalizedName = name.replace('\\', '/').toLowerCase(Locale.ROOT);
                    if ("[content_types].xml".equals(normalizedName)) {
                        hasContentTypes = true;
                    } else if ("word/document.xml".equals(normalizedName)) {
                        hasWordDocument = true;
                    }
                }
                if (hasContentTypes && hasWordDocument) {
                    return true;
                }
            }
        } catch (IOException | IllegalArgumentException ex) {
            return false;
        }
        return false;
    }
}
