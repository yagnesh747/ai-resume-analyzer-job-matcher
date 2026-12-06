package com.resumeanalyzer.ml;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Compares independently extracted resume skills against job description requirements.
 * Strictly separates explicit/user-confirmed matches from conservative inferred skills
 * and skills not detected in the supplied resume text.
 * Formula: Skill Match Score = (Explicitly Matched Job Skills / Total Unique JD Skills) * 100.
 */
@Component
public class SkillMatcher {

    public record InferredSkillMatch(
            String skill,
            String inferredFrom,
            String reason
    ) {
    }

    public record SkillMatchResult(
            List<String> matchedSkills,
            List<InferredSkillMatch> inferredMatches,
            List<String> skillsNotDetected,
            int totalJobSkills,
            int matchedSkillCount,
            int inferredSkillCount,
            double skillMatchScore
    ) {
    }

    private static final List<String> RELATIONAL_SQL_DBS = List.of("MySQL", "PostgreSQL", "Oracle", "SQLite");

    /**
     * Evaluates overlap strictly after resume skills and job description skills have been extracted independently.
     */
    public SkillMatchResult match(List<String> resumeSkills, List<String> jobSkills) {
        Set<String> uniqueJobSkills = deduplicatePreserveOrder(jobSkills);
        Set<String> resumeLowerSet = new LinkedHashSet<>();
        if (resumeSkills != null) {
            for (String skill : resumeSkills) {
                if (skill != null && !skill.isBlank()) {
                    resumeLowerSet.add(skill.trim().toLowerCase(Locale.ROOT));
                }
            }
        }

        if (uniqueJobSkills.isEmpty()) {
            return new SkillMatchResult(List.of(), List.of(), List.of(), 0, 0, 0, 0.0);
        }

        List<String> explicitMatched = new ArrayList<>();
        List<InferredSkillMatch> inferred = new ArrayList<>();
        List<String> notDetected = new ArrayList<>();

        for (String jobSkill : uniqueJobSkills) {
            String jobLower = jobSkill.toLowerCase(Locale.ROOT);
            if (resumeLowerSet.contains(jobLower)) {
                explicitMatched.add(jobSkill);
            } else {
                InferredSkillMatch inferredMatch = checkConservativeInference(jobSkill, resumeLowerSet);
                if (inferredMatch != null) {
                    inferred.add(inferredMatch);
                } else {
                    notDetected.add(jobSkill);
                }
            }
        }

        int total = uniqueJobSkills.size();
        int matchedCount = explicitMatched.size();
        double score = Math.round(((double) matchedCount / total) * 10000.0) / 100.0;

        return new SkillMatchResult(
                List.copyOf(explicitMatched),
                List.copyOf(inferred),
                List.copyOf(notDetected),
                total,
                matchedCount,
                inferred.size(),
                score
        );
    }

    private InferredSkillMatch checkConservativeInference(String jobSkill, Set<String> resumeLowerSet) {
        String jobLower = jobSkill.toLowerCase(Locale.ROOT);

        if ("spring framework".equals(jobLower) && resumeLowerSet.contains("spring boot")) {
            return new InferredSkillMatch(
                    jobSkill,
                    "Spring Boot",
                    "Inferred from 'Spring Boot' in resume (built on Spring Framework); 'Spring Framework' was not explicitly stated."
            );
        }

        if ("sql".equals(jobLower)) {
            for (String db : RELATIONAL_SQL_DBS) {
                if (resumeLowerSet.contains(db.toLowerCase(Locale.ROOT))) {
                    return new InferredSkillMatch(
                            jobSkill,
                            db,
                            "Inferred from relational SQL database '" + db + "' in resume; 'SQL' was not explicitly written."
                    );
                }
            }
        }

        if ("git".equals(jobLower) && resumeLowerSet.contains("github")) {
            return new InferredSkillMatch(
                    jobSkill,
                    "GitHub",
                    "Inferred from 'GitHub' workflow usage in resume; 'Git' was not explicitly stated."
            );
        }

        return null;
    }

    private Set<String> deduplicatePreserveOrder(List<String> skills) {
        Set<String> result = new LinkedHashSet<>();
        if (skills == null) {
            return result;
        }
        Set<String> seenLower = new LinkedHashSet<>();
        for (String skill : skills) {
            if (skill == null || skill.isBlank()) {
                continue;
            }
            String trimmed = skill.trim();
            String lower = trimmed.toLowerCase(Locale.ROOT);
            if (seenLower.add(lower)) {
                result.add(trimmed);
            }
        }
        return result;
    }
}
