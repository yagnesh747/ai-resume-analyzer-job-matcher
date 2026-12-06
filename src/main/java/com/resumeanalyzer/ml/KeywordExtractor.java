package com.resumeanalyzer.ml;

import com.resumeanalyzer.preprocessing.TextPreprocessor;
import opennlp.tools.stemmer.PorterStemmer;
import opennlp.tools.tokenize.SimpleTokenizer;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts meaningful domain and technical keywords using Apache OpenNLP tokenization,
 * Porter stemming on general terms, synonym normalization, and stopword filtering.
 */
@Component
public class KeywordExtractor {

    private static final Pattern TECHNICAL_TOKEN_PATTERN = Pattern.compile(
            "(?:\\.[a-z0-9]+|[a-z0-9]+(?:[_+#.-][a-z0-9+#]*)*)"
    );

    public static final Set<String> STOP_WORDS = Set.of(
            "a", "about", "above", "after", "again", "against", "all", "am", "an", "and",
            "any", "are", "as", "at", "be", "because", "been", "before", "being", "below",
            "between", "both", "but", "by", "can", "could", "did", "do", "does", "doing",
            "down", "during", "each", "few", "for", "from", "further", "had", "has", "have",
            "having", "he", "her", "here", "hers", "herself", "him", "himself", "his", "how",
            "i", "if", "in", "into", "is", "it", "its", "itself", "just", "me", "more",
            "most", "my", "myself", "no", "nor", "not", "now", "of", "off", "on", "once",
            "only", "or", "other", "our", "ours", "ourselves", "out", "over", "own", "same",
            "she", "should", "so", "some", "such", "than", "that", "the", "their", "theirs",
            "them", "themselves", "then", "there", "these", "they", "this", "those", "through",
            "to", "too", "under", "until", "up", "very", "was", "we", "were", "what", "when",
            "where", "which", "while", "who", "whom", "why", "will", "with", "would", "you",
            "your", "yours", "yourself", "yourselves", "using", "used", "use", "work", "working",
            "years", "year", "experience", "experienced", "strong", "knowledge", "good", "skills",
            "skill", "ability", "role", "team", "responsibilities", "responsibility", "requirements",
            "requirement", "required", "preferred", "candidate", "candidates", "company", "looking",
            "seeking", "opportunity", "apply", "benefits", "salary", "location", "including",
            "related", "field", "bachelor", "degree", "hands", "hands-on", "familiarity",
            "proficiency", "proficient", "proven", "solid", "excellent", "great", "plus", "etc",
            "must", "position", "environment", "members", "please", "well", "across", "within"
    );

    private static final Map<String, String> TOKEN_SYNONYMS = Map.ofEntries(
            Map.entry("js", "javascript"),
            Map.entry("ts", "typescript"),
            Map.entry("py", "python"),
            Map.entry("python3", "python"),
            Map.entry("cpp", "c++"),
            Map.entry("csharp", "c#"),
            Map.entry("c-sharp", "c#"),
            Map.entry("postgres", "postgresql"),
            Map.entry("mongo", "mongodb"),
            Map.entry("ml", "machine_learning"),
            Map.entry("dl", "deep_learning"),
            Map.entry("tf", "tensorflow"),
            Map.entry("html5", "html"),
            Map.entry("css3", "css"),
            Map.entry("debug", "debugging"),
            Map.entry("debugged", "debugging"),
            Map.entry("troubleshooting", "debugging"),
            Map.entry("troubleshoot", "debugging"),
            Map.entry("jpa", "hibernate"),
            Map.entry("oops", "oop"),
            Map.entry("algorithms", "dsa"),
            Map.entry("algorithm", "dsa"),
            Map.entry("k8s", "kubernetes")
    );

    private static final Set<String> PROTECTED_TECHNICAL_TOKENS = Set.of(
            "java", "core_java", "python", "c", "c++", "c#", "javascript", "typescript", "sql",
            "oop", "dsa", "collections_framework", "multithreading", "exception_handling", "problem_solving", "debugging",
            "html", "css", "react", "angular", "node.js", "express.js", "spring_framework", "spring_boot",
            "spring_data_jpa", "spring_security", "microservices", "rest_api", "json", "servlets", "jsp", "jdbc",
            "hibernate", ".net", "django", "flask", "fastapi", "mysql", "postgresql", "mongodb",
            "sqlite", "oracle", "machine_learning", "deep_learning", "nlp", "computer_vision", "pandas", "numpy",
            "scikit-learn", "tensorflow", "pytorch", "git", "github", "maven", "gradle", "junit",
            "mockito", "postman", "docker", "kubernetes", "ci_cd", "aws", "linux", "vs_code", "api", "apis"
    );

    private static final Set<String> DISPLAY_NOISE_WORDS = Set.of(
            "built", "developed", "designed", "implemented", "engineered", "created", "assisted",
            "collaborated", "wrote", "focused", "enthusiast", "application", "applications",
            "system", "systems", "project", "projects", "solution", "solutions", "module",
            "modules", "feature", "features", "task", "tasks", "tool", "tools", "technology",
            "technologies", "fundamental", "fundamentals", "foundation", "principle", "principles",
            "summary", "education", "certification", "certifications", "academic", "computer",
            "science", "engineering", "student", "developer", "engineer", "based", "modern",
            "clean", "scalable", "hands", "end", "via", "also"
    );

    private final TextPreprocessor textPreprocessor;

    public KeywordExtractor(TextPreprocessor textPreprocessor) {
        this.textPreprocessor = textPreprocessor;
    }

    /**
     * Tokenizes text into readable normalized keywords while preserving technical syntax.
     */
    public List<String> tokenizeKeywords(String text) {
        String normalized = textPreprocessor.normalizeForMatching(text);
        if (normalized.isEmpty()) {
            return List.of();
        }

        List<String> tokens = new ArrayList<>();
        Matcher matcher = TECHNICAL_TOKEN_PATTERN.matcher(normalized);
        while (matcher.find()) {
            String token = trimPunctuation(matcher.group());
            if (isValidKeywordToken(token)) {
                tokens.add(token);
            }
        }

        if (tokens.isEmpty()) {
            String[] rawTokens = SimpleTokenizer.INSTANCE.tokenize(normalized);
            for (String raw : rawTokens) {
                String clean = trimPunctuation(raw.toLowerCase(Locale.ROOT));
                if (isValidKeywordToken(clean)) {
                    tokens.add(clean);
                }
            }
        }
        return tokens;
    }

    /**
     * Tokenizes text for TF-IDF comparison with synonym normalization, technical term preservation,
     * stop-word removal, and Apache OpenNLP Porter stemming on general vocabulary.
     */
    public List<String> tokenizeForTfIdf(String text) {
        String synonymNormalized = textPreprocessor.normalizeSynonyms(text);
        if (synonymNormalized.isEmpty()) {
            return List.of();
        }

        PorterStemmer stemmer = new PorterStemmer();
        List<String> result = new ArrayList<>();

        Matcher matcher = TECHNICAL_TOKEN_PATTERN.matcher(synonymNormalized);
        while (matcher.find()) {
            String token = trimPunctuation(matcher.group());
            if (!isValidKeywordToken(token)) {
                continue;
            }
            String canonical = TOKEN_SYNONYMS.getOrDefault(token, token);
            if (!isValidKeywordToken(canonical)) {
                continue;
            }
            if (PROTECTED_TECHNICAL_TOKENS.contains(canonical)) {
                result.add(canonical);
            } else {
                String stemmed = stemmer.stem(canonical);
                if (stemmed != null && !stemmed.isBlank() && !STOP_WORDS.contains(stemmed)) {
                    result.add(stemmed);
                }
            }
        }

        if (result.isEmpty()) {
            String[] rawTokens = SimpleTokenizer.INSTANCE.tokenize(synonymNormalized);
            for (String raw : rawTokens) {
                String clean = trimPunctuation(raw.toLowerCase(Locale.ROOT));
                if (isValidKeywordToken(clean)) {
                    String canonical = TOKEN_SYNONYMS.getOrDefault(clean, clean);
                    result.add(PROTECTED_TECHNICAL_TOKENS.contains(canonical) ? canonical : stemmer.stem(canonical));
                }
            }
        }

        return result;
    }

    /**
     * Extracts the top N frequent meaningful technical and domain keywords from the input text,
     * filtering generic resume action verbs so actual domain terminology ranks highest.
     */
    public List<String> extractTopKeywords(String text, int limit) {
        List<String> tokens = tokenizeKeywords(text);
        if (tokens.isEmpty() || limit <= 0) {
            return List.of();
        }

        Map<String, Integer> freq = new LinkedHashMap<>();
        for (String token : tokens) {
            String canonical = TOKEN_SYNONYMS.getOrDefault(token, token);
            if (DISPLAY_NOISE_WORDS.contains(token) || DISPLAY_NOISE_WORDS.contains(canonical)) {
                continue;
            }
            int weight = PROTECTED_TECHNICAL_TOKENS.contains(canonical) ? 2 : 1;
            freq.merge(token, weight, Integer::sum);
        }

        return freq.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(limit)
                .map(Map.Entry::getKey)
                .toList();
    }

    private String trimPunctuation(String token) {
        if (token == null) {
            return "";
        }
        String t = token.trim();
        while (t.endsWith(".") || t.endsWith("-") || t.endsWith(",") || t.endsWith("_")) {
            t = t.substring(0, t.length() - 1);
        }
        while (t.startsWith("-") || t.startsWith("+") || t.startsWith("_")) {
            t = t.substring(1);
        }
        return t;
    }

    private boolean isValidKeywordToken(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        if (STOP_WORDS.contains(token)) {
            return false;
        }
        if (token.matches("\\d+")) {
            return false;
        }
        return token.equals("c") || token.length() >= 2;
    }
}
