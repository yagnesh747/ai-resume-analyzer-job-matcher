package com.resumeanalyzer.ml;

import com.resumeanalyzer.dto.InferredSkillEvidence;
import com.resumeanalyzer.dto.MatchedSkillEvidence;
import com.resumeanalyzer.preprocessing.TextPreprocessor;
import opennlp.tools.tokenize.SimpleTokenizer;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts normalized, deduplicated technical skills and supporting evidence snippets
 * exclusively from supplied text.
 */
@Component
public class SkillExtractor {

    private static final int MAX_SNIPPET_LENGTH = 200;

    private static final Pattern SECTION_HEADER_PATTERN = Pattern.compile(
            "^(?:summary|profile|career\\s+objective|objective|technical\\s+skills|core\\s+skills|skills|core\\s+competencies|"
                    + "technologies|tools\\s*&\\s*technologies|projects|academic\\s+projects|personal\\s+projects|key\\s+projects|"
                    + "experience|work\\s+experience|professional\\s+experience|internship|internship\\s+experience|internships|"
                    + "employment|certifications|certificates|education|academic\\s+background|coursework|achievements|awards)\\s*:?$",
            Pattern.CASE_INSENSITIVE
    );

    public record SectionedEvidence(String section, String snippet) {
    }

    private record SectionedSegment(String section, String text) {
    }

    private final SkillDictionary skillDictionary;
    private final TextPreprocessor textPreprocessor;

    public SkillExtractor(SkillDictionary skillDictionary, TextPreprocessor textPreprocessor) {
        this.skillDictionary = skillDictionary;
        this.textPreprocessor = textPreprocessor;
    }

    /**
     * Extracts canonical technical skills from text in dictionary order, without duplicates.
     */
    public List<String> extractSkills(String text) {
        String normalized = textPreprocessor.normalizeForMatching(text);
        if (normalized.isEmpty()) {
            return List.of();
        }

        Set<String> detected = new LinkedHashSet<>();
        for (SkillDictionary.SkillDefinition def : skillDictionary.getAllDefinitions()) {
            if (matchesDefinition(normalized, def)) {
                detected.add(def.canonicalName());
            }
        }
        return new ArrayList<>(detected);
    }

    /**
     * Normalizes a user-supplied or reviewed list of skill names, resolving aliases and removing duplicates.
     */
    public List<String> normalizeSkillList(List<String> rawSkills) {
        if (rawSkills == null || rawSkills.isEmpty()) {
            return List.of();
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String skill : rawSkills) {
            if (skill == null || skill.isBlank()) {
                continue;
            }
            String trimmed = skill.trim();
            String canonical = skillDictionary.resolve(trimmed)
                    .map(SkillDictionary.SkillDefinition::canonicalName)
                    .orElse(trimmed);
            normalized.add(canonical);
        }
        return new ArrayList<>(normalized);
    }

    /**
     * Groups a list of canonical skills by their dictionary category.
     */
    public Map<String, List<String>> categorizeSkills(List<String> skills) {
        Map<String, List<String>> grouped = new LinkedHashMap<>();
        if (skills == null || skills.isEmpty()) {
            return grouped;
        }
        for (String category : skillDictionary.getCategoryOrder()) {
            grouped.put(category, new ArrayList<>());
        }
        for (String skill : skills) {
            String category = skillDictionary.getCategoryForSkill(skill);
            grouped.computeIfAbsent(category, k -> new ArrayList<>()).add(skill);
        }
        grouped.entrySet().removeIf(entry -> entry.getValue().isEmpty());
        return grouped;
    }

    /**
     * Builds supporting evidence strictly from the supplied resume text for each explicitly matched skill,
     * and clearly labels user-confirmed manual additions that do not literally appear in the resume text.
     */
    public List<MatchedSkillEvidence> extractEvidence(String resumeText, List<String> matchedSkills) {
        if (matchedSkills == null || matchedSkills.isEmpty()) {
            return List.of();
        }
        String cleaned = textPreprocessor.cleanText(resumeText);
        List<SectionedSegment> segments = splitIntoSectionedSegments(cleaned);

        List<MatchedSkillEvidence> evidenceList = new ArrayList<>();
        for (String skill : matchedSkills) {
            String category = skillDictionary.getCategoryForSkill(skill);
            SectionedEvidence found = findSupportingEvidence(segments, skill);
            if (found != null) {
                evidenceList.add(new MatchedSkillEvidence(skill, category, found.section(), "EXPLICIT", found.snippet()));
            } else {
                evidenceList.add(new MatchedSkillEvidence(
                        skill,
                        category,
                        "Manual Review",
                        "USER_CONFIRMED",
                        "Manually confirmed by user during skill review (not literally detected in supplied resume text)."
                ));
            }
        }
        return evidenceList;
    }

    /**
     * Builds supporting resume evidence for inferred job requirements using only actual resume text
     * where the triggering related skill appeared.
     */
    public List<InferredSkillEvidence> buildInferredEvidence(
            String resumeText,
            List<SkillMatcher.InferredSkillMatch> inferredMatches
    ) {
        if (inferredMatches == null || inferredMatches.isEmpty()) {
            return List.of();
        }
        String cleaned = textPreprocessor.cleanText(resumeText);
        List<SectionedSegment> segments = splitIntoSectionedSegments(cleaned);

        List<InferredSkillEvidence> results = new ArrayList<>();
        for (SkillMatcher.InferredSkillMatch match : inferredMatches) {
            String category = skillDictionary.getCategoryForSkill(match.skill());
            SectionedEvidence sourceEvidence = findSupportingEvidence(segments, match.inferredFrom());
            String section = sourceEvidence != null ? sourceEvidence.section() : "Resume Text";
            String snippet = sourceEvidence != null
                    ? sourceEvidence.snippet()
                    : "Related skill '" + match.inferredFrom() + "' was confirmed by user review.";
            results.add(new InferredSkillEvidence(
                    match.skill(),
                    category,
                    match.inferredFrom(),
                    section,
                    snippet,
                    match.reason()
            ));
        }
        return results;
    }

    private SectionedEvidence findSupportingEvidence(List<SectionedSegment> segments, String skill) {
        SkillDictionary.SkillDefinition def = skillDictionary.resolve(skill).orElse(null);

        for (SectionedSegment segment : segments) {
            String segmentLower = segment.text().toLowerCase(Locale.ROOT);
            boolean hit = def != null
                    ? matchesDefinition(segmentLower, def)
                    : SkillDictionary.compileBoundaryPattern(skill).matcher(segmentLower).find();
            if (hit) {
                return new SectionedEvidence(segment.section(), formatSnippet(segment.text(), skill, def));
            }
        }
        return null;
    }

    private boolean matchesDefinition(String normalizedText, SkillDictionary.SkillDefinition def) {
        for (Pattern pattern : def.compiledPatterns()) {
            if (pattern.matcher(normalizedText).find()) {
                return true;
            }
        }
        return false;
    }

    private List<SectionedSegment> splitIntoSectionedSegments(String cleanedText) {
        List<SectionedSegment> segments = new ArrayList<>();
        if (cleanedText.isEmpty()) {
            return segments;
        }
        String currentSection = "Resume Text";
        String[] lines = cleanedText.split("\\n+");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            String detectedHeader = detectSectionHeader(trimmed);
            if (detectedHeader != null) {
                currentSection = detectedHeader;
                continue;
            }
            // Split long paragraphs into sentence-like segments while keeping versioned terms like Node.js intact
            String[] parts = trimmed.split("(?<=[.!?])\\s+(?=[A-Z])");
            for (String part : parts) {
                String s = part.trim();
                if (!s.isEmpty()) {
                    segments.add(new SectionedSegment(currentSection, s));
                }
            }
        }
        return segments;
    }

    private String detectSectionHeader(String line) {
        if (line.length() > 45) {
            return null;
        }
        if (SECTION_HEADER_PATTERN.matcher(line).matches()) {
            return toTitleCase(line.replaceAll(":+$", "").trim());
        }
        // Also recognize all-caps short headings like "EXPERIENCE & PROJECTS" or "CORE COMPETENCIES"
        String stripped = line.replaceAll(":+$", "").trim();
        String lower = stripped.toLowerCase(Locale.ROOT);
        if (lower.contains("skill") || lower.contains("project") || lower.contains("experience")
                || lower.contains("internship") || lower.contains("certification") || lower.contains("education")
                || lower.contains("summary")) {
            if (stripped.equals(stripped.toUpperCase(Locale.ROOT)) && stripped.split("\\s+").length <= 4) {
                return toTitleCase(stripped);
            }
        }
        return null;
    }

    private String toTitleCase(String input) {
        String[] words = input.toLowerCase(Locale.ROOT).split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            if (w.isEmpty()) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            if ("&".equals(w) || "and".equals(w)) {
                sb.append(w);
            } else {
                sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
        }
        return sb.toString();
    }

    private String formatSnippet(String segment, String skill, SkillDictionary.SkillDefinition def) {
        if (segment.length() <= MAX_SNIPPET_LENGTH) {
            return segment;
        }
        String lower = segment.toLowerCase(Locale.ROOT);
        int matchStart = 0;
        if (def != null) {
            for (Pattern p : def.compiledPatterns()) {
                Matcher m = p.matcher(lower);
                if (m.find()) {
                    matchStart = m.start();
                    break;
                }
            }
        } else {
            int idx = lower.indexOf(skill.toLowerCase(Locale.ROOT));
            if (idx >= 0) {
                matchStart = idx;
            }
        }

        int windowStart = Math.max(0, matchStart - 60);
        int windowEnd = Math.min(segment.length(), windowStart + MAX_SNIPPET_LENGTH);
        if (windowStart > 0) {
            int nextSpace = segment.indexOf(' ', windowStart);
            if (nextSpace > 0 && nextSpace < matchStart) {
                windowStart = nextSpace + 1;
            }
        }
        String slice = segment.substring(windowStart, windowEnd).trim();
        String[] tokens = SimpleTokenizer.INSTANCE.tokenize(slice);
        if (tokens.length == 0) {
            return segment.substring(0, Math.min(segment.length(), MAX_SNIPPET_LENGTH)).trim();
        }
        return (windowStart > 0 ? "..." : "") + slice + (windowEnd < segment.length() ? "..." : "");
    }
}
