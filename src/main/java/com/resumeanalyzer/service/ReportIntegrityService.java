package com.resumeanalyzer.service;

import com.resumeanalyzer.dto.InferredSkillEvidence;
import com.resumeanalyzer.dto.MatchedSkillEvidence;
import com.resumeanalyzer.dto.MatchingResponse;
import com.resumeanalyzer.dto.ReportRequest;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

/**
 * Generates and verifies per-server-session HMAC-SHA256 integrity signatures on analysis payloads
 * so clients cannot tamper with scores, skill counts, or evidence before downloading a PDF report.
 */
@Service
public class ReportIntegrityService {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private final SecretKeySpec secretKey;

    public ReportIntegrityService() {
        byte[] keyBytes = new byte[32];
        new SecureRandom().nextBytes(keyBytes);
        this.secretKey = new SecretKeySpec(keyBytes, HMAC_ALGORITHM);
    }

    public String sign(MatchingResponse response) {
        if (response == null) {
            return "";
        }
        String canonical = buildCanonicalPayload(
                response.jobTitle(),
                response.analysisTimestamp(),
                response.combinedScore(),
                response.skillMatchScore(),
                response.textSimilarityScore(),
                response.totalJobSkills(),
                response.matchedSkillCount(),
                response.inferredSkillCount(),
                response.matchedSkills(),
                response.explicitlyMatchedSkills(),
                response.manuallyConfirmedSkills(),
                response.matchedSkillsWithEvidence(),
                response.inferredSkills(),
                response.skillsNotDetected(),
                response.resumeKeywords(),
                response.jobKeywords(),
                response.improvementSuggestions(),
                response.scoreFormulaExplanation(),
                response.disclaimer()
        );
        return computeHmacBase64(canonical);
    }

    public boolean verify(ReportRequest request) {
        if (request == null || request.reportSignature() == null || request.reportSignature().isBlank()) {
            return false;
        }
        String canonical = buildCanonicalPayload(
                request.jobTitle(),
                request.analysisTimestamp(),
                request.combinedScore(),
                request.skillMatchScore(),
                request.textSimilarityScore(),
                request.totalJobSkills(),
                request.matchedSkillCount(),
                request.inferredSkillCount(),
                request.matchedSkills(),
                request.explicitlyMatchedSkills(),
                request.manuallyConfirmedSkills(),
                request.matchedSkillsWithEvidence(),
                request.inferredSkills(),
                request.skillsNotDetected(),
                request.resumeKeywords(),
                request.jobKeywords(),
                request.improvementSuggestions(),
                request.scoreFormulaExplanation(),
                request.disclaimer()
        );
        String expected = computeHmacBase64(canonical);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                request.reportSignature().trim().getBytes(StandardCharsets.UTF_8)
        );
    }

    private String computeHmacBase64(String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(secretKey);
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to compute report integrity signature.", ex);
        }
    }

    private String buildCanonicalPayload(
            String jobTitle,
            String analysisTimestamp,
            double combinedScore,
            double skillMatchScore,
            double textSimilarityScore,
            int totalJobSkills,
            int matchedSkillCount,
            int inferredSkillCount,
            List<String> matchedSkills,
            List<String> explicitlyMatchedSkills,
            List<String> manuallyConfirmedSkills,
            List<MatchedSkillEvidence> evidence,
            List<InferredSkillEvidence> inferredSkills,
            List<String> skillsNotDetected,
            List<String> resumeKeywords,
            List<String> jobKeywords,
            List<String> improvementSuggestions,
            String scoreFormulaExplanation,
            String disclaimer
    ) {
        StringBuilder sb = new StringBuilder();
        appendField(sb, jobTitle);
        appendField(sb, analysisTimestamp);
        appendField(sb, String.format(Locale.ROOT, "%.4f", combinedScore));
        appendField(sb, String.format(Locale.ROOT, "%.4f", skillMatchScore));
        appendField(sb, String.format(Locale.ROOT, "%.4f", textSimilarityScore));
        appendField(sb, Integer.toString(totalJobSkills));
        appendField(sb, Integer.toString(matchedSkillCount));
        appendField(sb, Integer.toString(inferredSkillCount));
        appendStringList(sb, matchedSkills);
        appendStringList(sb, explicitlyMatchedSkills);
        appendStringList(sb, manuallyConfirmedSkills);
        appendEvidenceList(sb, evidence);
        appendInferredList(sb, inferredSkills);
        appendStringList(sb, skillsNotDetected);
        appendStringList(sb, resumeKeywords);
        appendStringList(sb, jobKeywords);
        appendStringList(sb, improvementSuggestions);
        appendField(sb, scoreFormulaExplanation);
        appendField(sb, disclaimer);
        return sb.toString();
    }

    private void appendField(StringBuilder sb, String value) {
        String s = value == null ? "" : value;
        sb.append(s.length()).append(':').append(s).append('|');
    }

    private void appendStringList(StringBuilder sb, List<String> list) {
        if (list == null) {
            sb.append("0:|");
            return;
        }
        sb.append(list.size()).append('[');
        for (String item : list) {
            appendField(sb, item);
        }
        sb.append("]|");
    }

    private void appendEvidenceList(StringBuilder sb, List<MatchedSkillEvidence> list) {
        if (list == null) {
            sb.append("0:|");
            return;
        }
        sb.append(list.size()).append('[');
        for (MatchedSkillEvidence ev : list) {
            if (ev == null) {
                appendField(sb, "");
            } else {
                appendField(sb, ev.skill());
                appendField(sb, ev.category());
                appendField(sb, ev.section());
                appendField(sb, ev.matchType());
                appendField(sb, ev.evidenceSnippet());
            }
        }
        sb.append("]|");
    }

    private void appendInferredList(StringBuilder sb, List<InferredSkillEvidence> list) {
        if (list == null) {
            sb.append("0:|");
            return;
        }
        sb.append(list.size()).append('[');
        for (InferredSkillEvidence inf : list) {
            if (inf == null) {
                appendField(sb, "");
            } else {
                appendField(sb, inf.skill());
                appendField(sb, inf.category());
                appendField(sb, inf.inferredFrom());
                appendField(sb, inf.section());
                appendField(sb, inf.evidenceSnippet());
                appendField(sb, inf.reason());
            }
        }
        sb.append("]|");
    }
}

