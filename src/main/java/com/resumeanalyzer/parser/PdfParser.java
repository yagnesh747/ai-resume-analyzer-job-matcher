package com.resumeanalyzer.parser;

import com.resumeanalyzer.exception.FileParsingException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.regex.Pattern;

/**
 * Extracts readable text from multi-page PDF documents strictly in memory using Apache PDFBox.
 */
@Component
public class PdfParser {

    private static final Pattern HAS_ALPHANUMERIC = Pattern.compile("[\\p{Alnum}]");

    /**
     * Extracts text from PDF bytes.
     *
     * @param pdfBytes PDF file bytes in memory
     * @return extracted readable text
     * @throws FileParsingException if encrypted, corrupted, empty, or scanned with no text
     */
    public String extractText(byte[] pdfBytes) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new FileParsingException("The uploaded PDF file is empty.");
        }

        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            if (document.getNumberOfPages() == 0) {
                throw new FileParsingException("The uploaded PDF contains no pages.");
            }

            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            stripper.setLineSeparator("\n");

            String extracted = stripper.getText(document);
            if (extracted == null || extracted.isBlank() || !HAS_ALPHANUMERIC.matcher(extracted).find()) {
                throw new FileParsingException(
                        "No extractable text was found in the uploaded PDF. It appears to be a scanned image-only PDF "
                                + "or an empty document. Please upload a text-based PDF or paste your resume text manually."
                );
            }

            return extracted.trim();
        } catch (InvalidPasswordException ex) {
            throw new FileParsingException(
                    "The uploaded PDF is password-protected or encrypted. Please remove the password protection "
                            + "or paste your resume text manually.",
                    ex
            );
        } catch (FileParsingException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new FileParsingException(
                    "Unable to parse the PDF document. The file may be corrupted or malformed.",
                    ex
            );
        } catch (Exception ex) {
            throw new FileParsingException(
                    "Failed to extract text from the PDF document due to an unexpected format error.",
                    ex
            );
        }
    }
}

