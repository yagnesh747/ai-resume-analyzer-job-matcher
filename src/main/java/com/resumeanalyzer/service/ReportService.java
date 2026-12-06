package com.resumeanalyzer.service;

import com.resumeanalyzer.dto.InferredSkillEvidence;
import com.resumeanalyzer.dto.MatchedSkillEvidence;
import com.resumeanalyzer.dto.ReportRequest;
import com.resumeanalyzer.exception.FileParsingException;
import com.resumeanalyzer.ml.MatchingEngine;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.font.encoding.WinAnsiEncoding;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates clean, multi-page downloadable PDF analysis reports in memory using Apache PDFBox,
 * complete with explicit vs. manually confirmed vs. inferred skill breakdowns and page numbering.
 */
@Service
public class ReportService {

    private static final float MARGIN = 48f;
    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();
    private static final float CONTENT_WIDTH = PAGE_WIDTH - (2 * MARGIN);
    private static final float BOTTOM_MARGIN = 58f;

    private static final Color PRIMARY_NAVY = new Color(30, 41, 59);
    private static final Color ACCENT_BLUE = new Color(29, 99, 220);
    private static final Color SUCCESS_GREEN = new Color(16, 185, 129);
    private static final Color WARN_AMBER = new Color(217, 119, 6);
    private static final Color MUTED_SLATE = new Color(100, 116, 139);
    private static final Color CARD_BG = new Color(248, 250, 252);
    private static final Color BORDER_GRAY = new Color(226, 232, 240);

    /**
     * Renders the complete analysis report as an in-memory PDF byte array.
     */
    public byte[] generatePdfReport(ReportRequest report) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            PDFont boldFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDFont regularFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDFont italicFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_OBLIQUE);

            PdfWriterCursor cursor = new PdfWriterCursor(document, boldFont, regularFont, italicFont);
            cursor.startNewPage();

            // Header Banner
            cursor.drawBanner("AI Resume Analyzer and Job Matcher",
                    "Explainable Career-Support Match Report");

            String dateStr = (report.analysisTimestamp() != null && !report.analysisTimestamp().isBlank())
                    ? report.analysisTimestamp()
                    : ZonedDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z"));

            cursor.drawKeyValueLine("Target Job Title: ", safeText(report.jobTitle()));
            cursor.drawKeyValueLine("Analysis Date: ", safeText(dateStr));
            cursor.addSpace(10);

            List<MatchedSkillEvidence> allEvidence = report.matchedSkillsWithEvidence() != null
                    ? report.matchedSkillsWithEvidence() : List.of();
            List<MatchedSkillEvidence> explicitEvidence = allEvidence.stream()
                    .filter(ev -> !"USER_CONFIRMED".equalsIgnoreCase(ev.matchType()))
                    .toList();
            List<MatchedSkillEvidence> manualEvidence = allEvidence.stream()
                    .filter(ev -> "USER_CONFIRMED".equalsIgnoreCase(ev.matchType()))
                    .toList();

            List<String> explicitSkillsList = report.explicitlyMatchedSkills() != null
                    ? report.explicitlyMatchedSkills()
                    : explicitEvidence.stream().map(MatchedSkillEvidence::skill).toList();
            List<String> manualSkillsList = report.manuallyConfirmedSkills() != null
                    ? report.manuallyConfirmedSkills()
                    : manualEvidence.stream().map(MatchedSkillEvidence::skill).toList();
            if (explicitSkillsList.isEmpty() && manualSkillsList.isEmpty()
                    && report.matchedSkills() != null && !report.matchedSkills().isEmpty()) {
                explicitSkillsList = report.matchedSkills();
            }

            List<InferredSkillEvidence> inferredList = report.inferredSkills() != null ? report.inferredSkills() : List.of();
            int inferredCount = !inferredList.isEmpty() ? inferredList.size() : report.inferredSkillCount();
            List<String> notDetected = report.skillsNotDetected() != null ? report.skillsNotDetected() : List.of();

            // 1. Score Summary
            cursor.drawSectionHeader("1. Matching Score Summary");
            cursor.drawScoreSummaryBox(
                    report.combinedScore(),
                    report.skillMatchScore(),
                    report.textSimilarityScore(),
                    report.matchedSkillCount(),
                    report.totalJobSkills()
            );
            cursor.drawWrappedText(
                    "Total Unique JD Skills: " + report.totalJobSkills()
                            + "   |   Explicitly Matched: " + explicitSkillsList.size()
                            + "   |   Manually Confirmed: " + manualSkillsList.size()
                            + "   |   Inferred: " + inferredCount
                            + "   |   Not Detected: " + notDetected.size(),
                    boldFont, 9.0f, PRIMARY_NAVY, 14);
            cursor.addSpace(8);

            // 2. Methodology
            cursor.drawSectionHeader("2. Scoring Methodology & Formula");
            String formulaText = (report.scoreFormulaExplanation() != null && !report.scoreFormulaExplanation().isBlank())
                    ? report.scoreFormulaExplanation()
                    : MatchingEngine.FORMULA_EXPLANATION;
            cursor.drawWrappedText(formulaText, regularFont, 10, PRIMARY_NAVY, 14);
            cursor.addSpace(8);

            // 3. Explicitly Matched Skills & Supporting Resume Evidence
            cursor.drawSectionHeader("3. Explicitly Matched Skills & Supporting Resume Evidence");
            if (!explicitEvidence.isEmpty()) {
                for (MatchedSkillEvidence item : explicitEvidence) {
                    String sectionLabel = (item.section() != null && !item.section().isBlank()) ? item.section() : "Resume Text";
                    String title = "- " + safeText(item.skill()) + " [" + safeText(item.category())
                            + " | Section: " + safeText(sectionLabel) + " | Explicit Match]";
                    cursor.drawWrappedText(title, boldFont, 10, SUCCESS_GREEN.darker(), 14);
                    String snippet = "  Resume Evidence: " + safeText(item.evidenceSnippet());
                    cursor.drawWrappedText(snippet, regularFont, 9.5f, PRIMARY_NAVY, 13);
                    cursor.addSpace(3);
                }
            } else if (!explicitSkillsList.isEmpty()) {
                cursor.drawWrappedText("Explicitly Matched Skills: " + String.join(", ", explicitSkillsList),
                        regularFont, 10, PRIMARY_NAVY, 14);
            } else {
                cursor.drawWrappedText("No explicit job-description skills were detected verbatim in the supplied resume text.",
                        italicFont, 10, MUTED_SLATE, 14);
            }
            cursor.addSpace(8);

            // 4. Manually Confirmed Skills (Separate Category)
            cursor.drawSectionHeader("4. Manually Confirmed Skills (Added During Skill Review)");
            if (manualSkillsList.isEmpty()) {
                cursor.drawWrappedText("None added manually outside extracted resume text.",
                        regularFont, 10, MUTED_SLATE, 14);
            } else {
                cursor.drawWrappedText("User-Confirmed Skills: " + String.join(", ", manualSkillsList),
                        boldFont, 10, ACCENT_BLUE, 14);
                cursor.drawWrappedText(
                        "Note: These skills were manually confirmed by the user during Step 2 review rather than detected verbatim in the supplied resume text.",
                        italicFont, 9.5f, MUTED_SLATE, 13);
            }
            cursor.addSpace(8);

            // 5. Inferred Skills (Separate Category - Excluded from Explicit Skill Match %)
            cursor.drawSectionHeader("5. Inferred Skills (Separate Category - Not Counted as Explicit Matches)");
            if (inferredList.isEmpty()) {
                cursor.drawWrappedText("No inferred skills were triggered separately from explicit skill matches.",
                        regularFont, 10, MUTED_SLATE, 14);
            } else {
                for (InferredSkillEvidence inf : inferredList) {
                    String sectionLabel = (inf.section() != null && !inf.section().isBlank()) ? inf.section() : "Resume Text";
                    String title = "- " + safeText(inf.skill()) + " [Inferred from: " + safeText(inf.inferredFrom())
                            + " | Section: " + safeText(sectionLabel) + "]";
                    cursor.drawWrappedText(title, boldFont, 10, ACCENT_BLUE, 14);
                    String detail = "  Reason: " + safeText(inf.reason()) + " | Resume Quote: " + safeText(inf.evidenceSnippet());
                    cursor.drawWrappedText(detail, regularFont, 9.5f, PRIMARY_NAVY, 13);
                    cursor.addSpace(3);
                }
            }
            cursor.addSpace(8);

            // 6. Skills Not Detected in Supplied Resume Text
            cursor.drawSectionHeader("6. Skills & Keywords Not Detected in Supplied Resume Text");
            if (notDetected.isEmpty()) {
                cursor.drawWrappedText("All identified technical skills from the job description were accounted for.",
                        regularFont, 10, PRIMARY_NAVY, 14);
            } else {
                cursor.drawWrappedText(
                        "Not detected in supplied resume text: " + String.join(", ", notDetected),
                        boldFont, 10, WARN_AMBER, 14);
                cursor.drawWrappedText(
                        "Note: A skill listed as not detected in supplied resume text does not mean you do not possess it; it simply was not detected in the provided resume text or may be phrased differently.",
                        italicFont, 9.5f, MUTED_SLATE, 13);
            }
            cursor.addSpace(8);

            // 7. Extracted Keywords
            cursor.drawSectionHeader("7. Extracted Top Keywords");
            List<String> jobKw = report.jobKeywords() != null ? report.jobKeywords() : List.of();
            List<String> resKw = report.resumeKeywords() != null ? report.resumeKeywords() : List.of();
            cursor.drawWrappedText("Job Description Keywords: " + (jobKw.isEmpty() ? "None extracted" : String.join(", ", jobKw)),
                    regularFont, 9.5f, PRIMARY_NAVY, 13);
            cursor.addSpace(3);
            cursor.drawWrappedText("Resume Keywords: " + (resKw.isEmpty() ? "None extracted" : String.join(", ", resKw)),
                    regularFont, 9.5f, PRIMARY_NAVY, 13);
            cursor.addSpace(8);

            // 8. Evidence-Based Suggestions
            cursor.drawSectionHeader("8. Evidence-Based Improvement Suggestions");
            List<String> suggestions = report.improvementSuggestions() != null ? report.improvementSuggestions() : List.of();
            if (suggestions.isEmpty()) {
                cursor.drawWrappedText("No additional suggestions generated.", regularFont, 10, MUTED_SLATE, 14);
            } else {
                for (int i = 0; i < suggestions.size(); i++) {
                    cursor.drawWrappedText((i + 1) + ". " + safeText(suggestions.get(i)),
                            regularFont, 10, PRIMARY_NAVY, 14);
                    cursor.addSpace(3);
                }
            }
            cursor.addSpace(8);

            // 9. Privacy & Limitations Statement
            cursor.drawSectionHeader("9. Privacy & Limitations Statement");
            String disclaimer = (report.disclaimer() != null && !report.disclaimer().isBlank())
                    ? report.disclaimer()
                    : MatchingEngine.DISCLAIMER_TEXT;
            cursor.drawWrappedText(disclaimer, regularFont, 9.5f, MUTED_SLATE, 13);
            cursor.addSpace(3);
            cursor.drawWrappedText(
                    "Privacy Notice: Uploaded documents are processed strictly in memory and are never stored permanently or transmitted to external third-party AI APIs.",
                    italicFont, 9.5f, MUTED_SLATE, 13);

            cursor.close();
            addPageNumbersFooter(document, regularFont);
            document.save(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new FileParsingException("Failed to generate PDF analysis report.", ex);
        }
    }

    private void addPageNumbersFooter(PDDocument document, PDFont font) throws IOException {
        int totalPages = document.getNumberOfPages();
        for (int i = 0; i < totalPages; i++) {
            PDPage page = document.getPage(i);
            try (PDPageContentStream footerStream = new PDPageContentStream(
                    document, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
                footerStream.setStrokingColor(BORDER_GRAY);
                footerStream.setLineWidth(0.75f);
                footerStream.moveTo(MARGIN, 36f);
                footerStream.lineTo(MARGIN + CONTENT_WIDTH, 36f);
                footerStream.stroke();

                String leftText = "ResumeAI | Explainable Career-Support Report (In-Memory Privacy-First Processing)";
                String rightText = "Page " + (i + 1) + " of " + totalPages;

                footerStream.beginText();
                footerStream.setFont(font, 8.5f);
                footerStream.setNonStrokingColor(MUTED_SLATE);
                footerStream.newLineAtOffset(MARGIN, 23f);
                footerStream.showText(leftText);
                footerStream.endText();

                float rightWidth = font.getStringWidth(rightText) / 1000f * 8.5f;
                footerStream.beginText();
                footerStream.setFont(font, 8.5f);
                footerStream.setNonStrokingColor(MUTED_SLATE);
                footerStream.newLineAtOffset(MARGIN + CONTENT_WIDTH - rightWidth, 23f);
                footerStream.showText(rightText);
                footerStream.endText();
            }
        }
    }

    /**
     * Sanitizes Unicode text so PDFBox Standard 14 WinAnsi fonts never fail on special symbols.
     */
    public static String safeText(String input) {
        if (input == null) {
            return "";
        }
        String replaced = input
                .replace("×", "x")
                .replace("–", "-")
                .replace("—", "-")
                .replace("•", "*")
                .replace("●", "*")
                .replace("“", "\"")
                .replace("”", "\"")
                .replace("‘", "'")
                .replace("’", "'")
                .replace("…", "...")
                .replace("\r\n", " ")
                .replace("\n", " ")
                .replace("\r", " ")
                .replace("\t", " ");

        StringBuilder sb = new StringBuilder(replaced.length());
        for (int i = 0; i < replaced.length(); i++) {
            char ch = replaced.charAt(i);
            if (ch >= 32 && WinAnsiEncoding.INSTANCE.contains(ch)) {
                sb.append(ch);
            } else if (ch >= 32) {
                sb.append(' ');
            }
        }
        return sb.toString().replaceAll("\\s+", " ").trim();
    }

    private static final class PdfWriterCursor {
        private final PDDocument document;
        private final PDFont boldFont;
        private final PDFont regularFont;
        private final PDFont italicFont;
        private PDPageContentStream content;
        private float y;

        PdfWriterCursor(PDDocument document, PDFont boldFont, PDFont regularFont, PDFont italicFont) {
            this.document = document;
            this.boldFont = boldFont;
            this.regularFont = regularFont;
            this.italicFont = italicFont;
        }

        void startNewPage() throws IOException {
            if (content != null) {
                content.close();
            }
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            content = new PDPageContentStream(document, page);
            y = PAGE_HEIGHT - MARGIN;
        }

        void ensureSpace(float neededHeight) throws IOException {
            if (y - neededHeight < BOTTOM_MARGIN) {
                startNewPage();
            }
        }

        void addSpace(float points) {
            y -= points;
        }

        void drawBanner(String title, String subtitle) throws IOException {
            float bannerHeight = 56f;
            ensureSpace(bannerHeight + 12f);

            content.setNonStrokingColor(PRIMARY_NAVY);
            content.addRect(MARGIN, y - bannerHeight, CONTENT_WIDTH, bannerHeight);
            content.fill();

            content.beginText();
            content.setFont(boldFont, 16);
            content.setNonStrokingColor(Color.WHITE);
            content.newLineAtOffset(MARGIN + 16, y - 24);
            content.showText(safeText(title));
            content.endText();

            content.beginText();
            content.setFont(regularFont, 10);
            content.setNonStrokingColor(new Color(203, 213, 225));
            content.newLineAtOffset(MARGIN + 16, y - 42);
            content.showText(safeText(subtitle));
            content.endText();

            y -= (bannerHeight + 14);
        }

        void drawKeyValueLine(String label, String value) throws IOException {
            ensureSpace(16f);
            content.beginText();
            content.setFont(boldFont, 10.5f);
            content.setNonStrokingColor(PRIMARY_NAVY);
            content.newLineAtOffset(MARGIN, y);
            content.showText(safeText(label));
            content.setFont(regularFont, 10.5f);
            content.showText(safeText(value));
            content.endText();
            y -= 15f;
        }

        void drawSectionHeader(String heading) throws IOException {
            ensureSpace(24f);
            content.beginText();
            content.setFont(boldFont, 12);
            content.setNonStrokingColor(ACCENT_BLUE);
            content.newLineAtOffset(MARGIN, y);
            content.showText(safeText(heading));
            content.endText();

            y -= 5f;
            content.setStrokingColor(BORDER_GRAY);
            content.setLineWidth(1f);
            content.moveTo(MARGIN, y);
            content.lineTo(MARGIN + CONTENT_WIDTH, y);
            content.stroke();
            y -= 14f;
        }

        void drawScoreSummaryBox(double combined, double skillScore, double textScore, int matchedCount, int totalSkills) throws IOException {
            float boxHeight = 58f;
            ensureSpace(boxHeight + 8f);

            content.setNonStrokingColor(CARD_BG);
            content.addRect(MARGIN, y - boxHeight, CONTENT_WIDTH, boxHeight);
            content.fill();

            content.setStrokingColor(BORDER_GRAY);
            content.addRect(MARGIN, y - boxHeight, CONTENT_WIDTH, boxHeight);
            content.stroke();

            float colWidth = CONTENT_WIDTH / 4f;
            drawMetricCell(MARGIN + 10, y - 20, "Combined Score", String.format("%.2f%%", combined), ACCENT_BLUE);
            drawMetricCell(MARGIN + colWidth + 10, y - 20, "Skill Match (70%)", String.format("%.2f%%", skillScore), SUCCESS_GREEN.darker());
            drawMetricCell(MARGIN + (2 * colWidth) + 10, y - 20, "TF-IDF Sim (30%)", String.format("%.2f%%", textScore), PRIMARY_NAVY);
            drawMetricCell(MARGIN + (3 * colWidth) + 10, y - 20, "Confirmed / Total", matchedCount + " / " + totalSkills, WARN_AMBER);

            y -= (boxHeight + 8);
        }

        private void drawMetricCell(float x, float topY, String label, String value, Color valueColor) throws IOException {
            content.beginText();
            content.setFont(regularFont, 8.5f);
            content.setNonStrokingColor(MUTED_SLATE);
            content.newLineAtOffset(x, topY);
            content.showText(safeText(label));
            content.endText();

            content.beginText();
            content.setFont(boldFont, 14f);
            content.setNonStrokingColor(valueColor);
            content.newLineAtOffset(x, topY - 22);
            content.showText(safeText(value));
            content.endText();
        }

        void drawWrappedText(String text, PDFont font, float fontSize, Color color, float leading) throws IOException {
            List<String> lines = wrapLines(safeText(text), font, fontSize, CONTENT_WIDTH);
            for (String line : lines) {
                ensureSpace(leading + 2f);
                content.beginText();
                content.setFont(font, fontSize);
                content.setNonStrokingColor(color);
                content.newLineAtOffset(MARGIN, y);
                content.showText(line);
                content.endText();
                y -= leading;
            }
        }

        private List<String> wrapLines(String text, PDFont font, float fontSize, float maxWidth) throws IOException {
            List<String> result = new ArrayList<>();
            if (text.isEmpty()) {
                return result;
            }
            String[] words = text.split("\\s+");
            StringBuilder currentLine = new StringBuilder();
            for (String word : words) {
                String candidate = currentLine.isEmpty() ? word : currentLine + " " + word;
                float width = font.getStringWidth(candidate) / 1000f * fontSize;
                if (width <= maxWidth) {
                    currentLine = new StringBuilder(candidate);
                    continue;
                }

                if (!currentLine.isEmpty()) {
                    result.add(currentLine.toString());
                    currentLine = new StringBuilder();
                }

                float wordWidth = font.getStringWidth(word) / 1000f * fontSize;
                if (wordWidth <= maxWidth) {
                    currentLine = new StringBuilder(word);
                } else {
                    // Split unbroken long URLs or tokens cleanly by rendered character width
                    StringBuilder chunk = new StringBuilder();
                    for (int i = 0; i < word.length(); i++) {
                        char ch = word.charAt(i);
                        String nextChunk = chunk.toString() + ch;
                        float nextWidth = font.getStringWidth(nextChunk) / 1000f * fontSize;
                        if (nextWidth > maxWidth && !chunk.isEmpty()) {
                            result.add(chunk.toString());
                            chunk = new StringBuilder().append(ch);
                        } else {
                            chunk.append(ch);
                        }
                    }
                    currentLine = chunk;
                }
            }
            if (!currentLine.isEmpty()) {
                result.add(currentLine.toString());
            }
            return result;
        }

        void close() throws IOException {
            if (content != null) {
                content.close();
            }
        }
    }
}
