package com.resumeanalyzer.ml;

import com.resumeanalyzer.dto.InferredSkillEvidence;
import com.resumeanalyzer.dto.MatchedSkillEvidence;
import com.resumeanalyzer.dto.MatchingResponse;
import com.resumeanalyzer.preprocessing.TextPreprocessor;
import org.springframework.stereotype.Component;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Core AI/ML matching engine combining rule-based explicit skill matching (70% weight)
 * with TF-IDF + Cosine Similarity text comparison (30% weight) and explainable feedback.
 */
@Component
public class MatchingEngine {

    public static final double SKILL_WEIGHT = 0.70;
    public static final double TEXT_SIMILARITY_WEIGHT = 0.30;

    public static final String FORMULA_EXPLANATION =
            "Combined Score = (Skill Match Score × 0.70) + (TF-IDF Cosine Similarity × 0.30). "
                    + "Skill Match Score counts confirmed/explicitly detected resume skills out of total unique job-description skills (inferred skills are reported separately and excluded). "
                    + "TF-IDF Cosine Similarity measures overall contextual and keyword vocabulary alignment.";

    public static final String DISCLAIMER_TEXT =
            "Career-Support Indicator Only: This combined score reflects text and skill similarity in the supplied documents. "
                    + "It is NOT a hiring probability, candidate ranking, or prediction of interview selection. "
                    + "Terms listed as 'Not detected in supplied resume text' may still be skills you possess that were omitted or phrased differently.";

    private final TextPreprocessor textPreprocessor;
    private final SkillExtractor skillExtractor;
    private final KeywordExtractor keywordExtractor;
    private final SkillMatcher skillMatcher;
    private final TfIdfMatcher tfIdfMatcher;

    public MatchingEngine(
            TextPreprocessor textPreprocessor,
            SkillExtractor skillExtractor,
            KeywordExtractor keywordExtractor,
            SkillMatcher skillMatcher,
            TfIdfMatcher tfIdfMatcher
    ) {
        this.textPreprocessor = textPreprocessor;
        this.skillExtractor = skillExtractor;
        this.keywordExtractor = keywordExtractor;
        this.skillMatcher = skillMatcher;
        this.tfIdfMatcher = tfIdfMatcher;
    }

    /**
     * Runs the complete explainable matching pipeline with strict separation between
     * resume extraction, job description extraction, and post-extraction matching.
     */
    public MatchingResponse analyze(
            String jobTitle,
            String jobDescription,
            String resumeText,
            List<String> customResumeSkills,
            List<String> customJobSkills
    ) {
        String cleanedResume = textPreprocessor.cleanText(resumeText);
        String cleanedJob = textPreprocessor.cleanText(jobDescription);

        // 1. Extract resume skills exclusively from original resume text (preserving raw truth)
        List<String> extractedResumeSkills = skillExtractor.extractSkills(cleanedResume);
        Set<String> extractedLowerSet = new LinkedHashSet<>();
        for (String skill : extractedResumeSkills) {
            extractedLowerSet.add(skill.toLowerCase(Locale.ROOT));
        }

        // Respect explicit user corrections during review, even if empty
        List<String> resumeSkills = (customResumeSkills != null)
                ? skillExtractor.normalizeSkillList(customResumeSkills)
                : extractedResumeSkills;

        // 2. Extract job requirements independently from the job description
        List<String> jobSkills = (customJobSkills != null)
                ? skillExtractor.normalizeSkillList(customJobSkills)
                : skillExtractor.extractSkills(cleanedJob);

        // 3. Compare the two extracted skill sets post-extraction
        SkillMatcher.SkillMatchResult skillResult = skillMatcher.match(resumeSkills, jobSkills);
        double textSimilarityScore = tfIdfMatcher.calculateSimilarityPercentage(cleanedResume, cleanedJob);

        double combinedScore = roundTwoDecimals(
                (skillResult.skillMatchScore() * SKILL_WEIGHT) + (textSimilarityScore * TEXT_SIMILARITY_WEIGHT)
        );

        // 4. Collect verifiable evidence exclusively from supplied resume text, keeping manually added skills separate
        List<MatchedSkillEvidence> evidence = skillExtractor.extractEvidence(cleanedResume, skillResult.matchedSkills());
        List<String> explicitlyMatchedSkills = new ArrayList<>();
        List<String> manuallyConfirmedSkills = new ArrayList<>();
        for (MatchedSkillEvidence ev : evidence) {
            if ("USER_CONFIRMED".equalsIgnoreCase(ev.matchType())) {
                manuallyConfirmedSkills.add(ev.skill());
            } else if (extractedLowerSet.contains(ev.skill().toLowerCase(Locale.ROOT))) {
                explicitlyMatchedSkills.add(ev.skill());
            } else {
                manuallyConfirmedSkills.add(ev.skill());
            }
        }

        List<InferredSkillEvidence> inferredEvidence = skillExtractor.buildInferredEvidence(cleanedResume, skillResult.inferredMatches());

        Map<String, List<String>> resumeByCategory = skillExtractor.categorizeSkills(resumeSkills);
        Map<String, List<String>> jobByCategory = skillExtractor.categorizeSkills(jobSkills);

        List<String> resumeKeywords = keywordExtractor.extractTopKeywords(cleanedResume, 20);
        List<String> jobKeywords = keywordExtractor.extractTopKeywords(cleanedJob, 20);

        List<String> suggestions = generateSuggestions(
                cleanedResume,
                cleanedJob,
                skillResult,
                explicitlyMatchedSkills,
                manuallyConfirmedSkills,
                inferredEvidence,
                textSimilarityScore,
                combinedScore
        );

        String timestamp = ZonedDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z"));

        return new MatchingResponse(
                jobTitle == null ? "" : jobTitle.trim(),
                timestamp,
                combinedScore,
                skillResult.skillMatchScore(),
                textSimilarityScore,
                skillResult.totalJobSkills(),
                skillResult.matchedSkillCount(),
                skillResult.inferredSkillCount(),
                skillResult.matchedSkills(),
                List.copyOf(explicitlyMatchedSkills),
                List.copyOf(manuallyConfirmedSkills),
                evidence,
                inferredEvidence,
                skillResult.skillsNotDetected(),
                resumeSkills,
                jobSkills,
                resumeByCategory,
                jobByCategory,
                resumeKeywords,
                jobKeywords,
                suggestions,
                FORMULA_EXPLANATION,
                DISCLAIMER_TEXT
        );
    }

    private List<String> generateSuggestions(
            String cleanedResume,
            String cleanedJob,
            SkillMatcher.SkillMatchResult skillResult,
            List<String> explicitlyMatchedSkills,
            List<String> manuallyConfirmedSkills,
            List<InferredSkillEvidence> inferredEvidence,
            double textSimilarityScore,
            double combinedScore
    ) {
        List<String> suggestions = new ArrayList<>();

        if (cleanedResume.isEmpty()) {
            suggestions.add("No resume text was supplied. Upload a readable PDF/DOCX file or paste your resume content to run an analysis.");
            return suggestions;
        }

        if (cleanedJob.isEmpty()) {
            suggestions.add("No job description text was supplied. Paste a complete job description to compare skills and keywords.");
            return suggestions;
        }

        Set<String> matchedLower = new LinkedHashSet<>();
        for (String s : skillResult.matchedSkills()) {
            matchedLower.add(s.toLowerCase(Locale.ROOT));
        }
        Set<String> missingLower = new LinkedHashSet<>();
        for (String s : skillResult.skillsNotDetected()) {
            missingLower.add(s.toLowerCase(Locale.ROOT));
        }

        if (skillResult.totalJobSkills() == 0) {
            suggestions.add("No technical dictionary skills were detected in the supplied job description, so the Skill Match component is 0%. Include the full technical requirements section of the job posting for more accurate skill matching.");
        } else {
            if (!explicitlyMatchedSkills.isEmpty()) {
                String matchedPreview = String.join(", ", explicitlyMatchedSkills.stream().limit(5).toList());
                if (matchedLower.contains("java") && matchedLower.contains("object-oriented programming (oop)")) {
                    suggestions.add("Core Java & OOP strengths detected: Your resume explicitly demonstrates Java and Object-Oriented Programming (OOP) alongside "
                            + matchedPreview + ". Highlight measurable engineering outcomes in your Java/OOP project bullets.");
                } else if (skillResult.skillMatchScore() >= 75.0) {
                    suggestions.add("Explicit strengths detected: Your resume explicitly aligns on " + explicitlyMatchedSkills.size()
                            + " of " + skillResult.totalJobSkills() + " unique JD skills (" + matchedPreview
                            + "). Highlight measurable outcomes and architecture decisions in your bullets for these skills.");
                } else {
                    suggestions.add("Explicit strengths detected: Your resume explicitly matched " + matchedPreview + " ("
                            + explicitlyMatchedSkills.size() + " of " + skillResult.totalJobSkills()
                            + " unique JD skills). Emphasize concrete deliverables where you applied these skills.");
                }
            } else if (manuallyConfirmedSkills.isEmpty()) {
                suggestions.add("None of the explicit technical skills required in this job description were found in the supplied resume text. Verify that your resume text extracted properly and uses standard industry names for tools you actually know.");
            }

            if (!manuallyConfirmedSkills.isEmpty()) {
                suggestions.add("Manually confirmed skills: " + String.join(", ", manuallyConfirmedSkills)
                        + " were added during skill review rather than detected verbatim in your resume text. Ensure you include concrete project bullets mentioning them if they reflect your genuine experience.");
            }

            if (matchedLower.contains("sql") && missingLower.contains("mysql")) {
                suggestions.add("SQL vs. MySQL distinction: General SQL was detected in your resume, whereas MySQL specifically was not detected. If you worked with MySQL directly (as distinct from standard SQL or another database), specify MySQL in the relevant project bullet.");
            }

            if (missingLower.contains("spring boot")) {
                suggestions.add("Spring Boot was not detected in supplied resume text. If you have built REST services or backend modules with Spring Boot—or plan to learn it for Java backend roles—highlight genuine Spring Boot implementation experience rather than listing it without project context.");
            }

            if (!inferredEvidence.isEmpty()) {
                String inferredNames = String.join(", ", inferredEvidence.stream().map(InferredSkillEvidence::skill).toList());
                suggestions.add("Inferred (not explicitly stated) skills: " + inferredNames
                        + ". These are kept separate from explicit matches; if you directly use them, stating them explicitly in your Technical Skills or Projects section improves ATS readability.");
            }

            if (!skillResult.skillsNotDetected().isEmpty()) {
                String missingPreview = String.join(", ", skillResult.skillsNotDetected());
                suggestions.add("Not detected in supplied resume text: " + missingPreview
                        + ". Only if you genuinely possess experience with any of these technologies, consider adding relevant project or work examples using standard terminology (never claim skills you do not possess).");
            }
        }

        if (skillResult.matchedSkillCount() > 0 && textSimilarityScore < 45.0) {
            suggestions.add("Technical skills matched, but contextual vocabulary alignment (TF-IDF Similarity: "
                    + textSimilarityScore + "%) is moderate or low. Improving your project descriptions with accurate technical terminology describing your real responsibilities can improve clarity.");
        } else if (textSimilarityScore < 35.0) {
            suggestions.add("Overall vocabulary alignment (TF-IDF Cosine Similarity: " + textSimilarityScore
                    + "%) is relatively low. Mirroring accurate domain terminology from your actual experience can improve contextual alignment.");
        } else if (textSimilarityScore >= 60.0) {
            suggestions.add("Contextual vocabulary alignment is strong (TF-IDF Cosine Similarity: "
                    + textSimilarityScore + "%), indicating consistent domain terminology between your resume and the role description.");
        }

        if (!hasProjectDetails(cleanedResume)) {
            suggestions.add("Your resume appears to lack detailed project descriptions. Adding concise project bullets explaining the problem, tools used, and your contribution helps showcase applied technical skills.");
        } else if (textPreprocessor.countWords(cleanedResume) < 80) {
            suggestions.add("The supplied resume text is brief (" + textPreprocessor.countWords(cleanedResume)
                    + " words). Expanding on actual project architectures, responsibilities, and tools you used provides richer evidence for review.");
        }

        if (combinedScore > 0 && suggestions.isEmpty()) {
            suggestions.add("Your resume demonstrates solid alignment with the supplied job description. Review each matched skill snippet to ensure key projects remain concise and verifiable.");
        }

        return suggestions;
    }

    private boolean hasProjectDetails(String cleanedResume) {
        String lower = cleanedResume.toLowerCase(Locale.ROOT);
        return lower.contains("project")
                || lower.contains("built ")
                || lower.contains("developed ")
                || lower.contains("implemented ")
                || lower.contains("engineered ")
                || lower.contains("designed ")
                || lower.contains("created ");
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
