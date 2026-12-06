package com.resumeanalyzer.parser;

import com.resumeanalyzer.exception.FileParsingException;
import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFHeader;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Extracts readable text from DOCX documents (paragraphs, tables, and headers)
 * strictly in memory using Apache POI.
 */
@Component
public class DocxParser {

    private static final Pattern HAS_ALPHANUMERIC = Pattern.compile("[\\p{Alnum}]");
    private static final double MIN_INFLATE_RATIO = 0.01d;
    private static final long MAX_ENTRY_SIZE_BYTES = 10L * 1024 * 1024; // 10 MB
    private static final long MAX_TEXT_SIZE_BYTES = 5L * 1024 * 1024;  // 5 MB

    static {
        configureZipBombProtection();
    }

    public static void configureZipBombProtection() {
        ZipSecureFile.setMinInflateRatio(MIN_INFLATE_RATIO);
        ZipSecureFile.setMaxEntrySize(MAX_ENTRY_SIZE_BYTES);
        ZipSecureFile.setMaxTextSize(MAX_TEXT_SIZE_BYTES);
    }

    /**
     * Extracts structured text from DOCX bytes.
     *
     * @param docxBytes DOCX file bytes in memory
     * @return extracted readable text
     * @throws FileParsingException if corrupted, invalid OOXML, or empty
     */
    public String extractText(byte[] docxBytes) {
        if (docxBytes == null || docxBytes.length == 0) {
            throw new FileParsingException("The uploaded DOCX file is empty.");
        }

        configureZipBombProtection();

        try (InputStream is = new ByteArrayInputStream(docxBytes);
             XWPFDocument document = new XWPFDocument(is)) {

            StringBuilder sb = new StringBuilder();

            // Extract header text (if present, deduplicated)
            Set<String> headerLines = new LinkedHashSet<>();
            for (XWPFHeader header : document.getHeaderList()) {
                for (XWPFParagraph p : header.getParagraphs()) {
                    String text = p.getText();
                    if (text != null && !text.isBlank()) {
                        headerLines.add(text.trim());
                    }
                }
            }
            for (String line : headerLines) {
                sb.append(line).append('\n');
            }

            // Preserve document order across paragraphs and tables
            for (IBodyElement element : document.getBodyElements()) {
                if (element instanceof XWPFParagraph paragraph) {
                    String text = paragraph.getText();
                    if (text != null && !text.isBlank()) {
                        sb.append(text.trim()).append('\n');
                    }
                } else if (element instanceof XWPFTable table) {
                    appendTable(table, sb);
                }
            }

            String extracted = sb.toString().trim();
            if (extracted.isEmpty() || !HAS_ALPHANUMERIC.matcher(extracted).find()) {
                throw new FileParsingException(
                        "No extractable text was found in the uploaded DOCX document. The file appears to be empty."
                );
            }

            return extracted;
        } catch (FileParsingException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new FileParsingException(
                    "Unable to read the DOCX document. The file may be corrupted or malformed.",
                    ex
            );
        } catch (Exception ex) {
            throw new FileParsingException(
                    "Unable to parse the DOCX document. Please ensure the file is a valid Word (.docx) document.",
                    ex
            );
        }
    }

    private void appendTable(XWPFTable table, StringBuilder sb) {
        for (XWPFTableRow row : table.getRows()) {
            List<String> cellTexts = new ArrayList<>();
            for (XWPFTableCell cell : row.getTableCells()) {
                String cellText = cell.getText();
                if (cellText != null && !cellText.isBlank()) {
                    cellTexts.add(cellText.trim());
                }
            }
            if (!cellTexts.isEmpty()) {
                sb.append(String.join(" | ", cellTexts)).append('\n');
            }
        }
    }
}

