package com.resumeanalyzer.ml;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Configurable and expandable dictionary of technical skills, categories, and boundary-safe regex matchers.
 */
@Component
public class SkillDictionary {

    private static final Logger log = LoggerFactory.getLogger(SkillDictionary.class);

    public record SkillDefinition(
            String canonicalName,
            String category,
            List<String> aliases,
            List<Pattern> compiledPatterns
    ) {
    }

    private final List<SkillDefinition> definitions = new ArrayList<>();
    private final Map<String, SkillDefinition> byCanonicalLower = new LinkedHashMap<>();
    private final Map<String, SkillDefinition> byAliasLower = new LinkedHashMap<>();
    private final List<String> categoryOrder = new ArrayList<>();

    public SkillDictionary() {
        loadFromClasspath("/skills-dictionary.json");
    }

    public SkillDictionary(InputStream jsonStream) {
        loadFromStream(jsonStream);
    }

    private void loadFromClasspath(String resourcePath) {
        try (InputStream is = SkillDictionary.class.getResourceAsStream(resourcePath)) {
            if (is != null) {
                loadFromStream(is);
                return;
            }
        } catch (IOException ex) {
            log.warn("Failed to read skills dictionary from classpath; falling back to built-in defaults.", ex);
        }
        loadDefaults();
    }

    private void loadFromStream(InputStream is) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(is);
            JsonNode categories = root.get("categories");
            if (categories == null || !categories.isArray()) {
                loadDefaults();
                return;
            }
            for (JsonNode categoryNode : categories) {
                String categoryName = categoryNode.path("name").asText("Other");
                if (!categoryOrder.contains(categoryName)) {
                    categoryOrder.add(categoryName);
                }
                JsonNode skillsNode = categoryNode.get("skills");
                if (skillsNode != null && skillsNode.isArray()) {
                    for (JsonNode skillNode : skillsNode) {
                        String canonical = skillNode.path("name").asText("").trim();
                        if (canonical.isEmpty()) {
                            continue;
                        }
                        List<String> aliases = new ArrayList<>();
                        JsonNode aliasesNode = skillNode.get("aliases");
                        if (aliasesNode != null && aliasesNode.isArray()) {
                            for (JsonNode aliasNode : aliasesNode) {
                                String alias = aliasNode.asText("").trim();
                                if (!alias.isEmpty()) {
                                    aliases.add(alias);
                                }
                            }
                        }
                        registerSkill(canonical, categoryName, aliases);
                    }
                }
            }
        } catch (IOException ex) {
            log.warn("Failed to parse skills dictionary stream; using built-in default skill definitions.", ex);
            loadDefaults();
        }
    }

    /**
     * Registers or extends a skill definition dynamically.
     */
    public final void registerSkill(String canonicalName, String category, List<String> aliases) {
        Set<String> aliasSet = new LinkedHashSet<>();
        aliasSet.add(canonicalName.toLowerCase(Locale.ROOT));
        if (aliases != null) {
            for (String alias : aliases) {
                if (alias != null && !alias.isBlank()) {
                    aliasSet.add(alias.toLowerCase(Locale.ROOT).trim());
                }
            }
        }

        List<String> sortedAliases = new ArrayList<>(aliasSet);
        sortedAliases.sort((a, b) -> Integer.compare(b.length(), a.length()));

        List<Pattern> patterns = new ArrayList<>();
        for (String alias : sortedAliases) {
            patterns.add(compileBoundaryPattern(alias));
        }

        SkillDefinition def = new SkillDefinition(canonicalName, category, List.copyOf(sortedAliases), List.copyOf(patterns));
        definitions.add(def);
        byCanonicalLower.put(canonicalName.toLowerCase(Locale.ROOT), def);
        for (String alias : sortedAliases) {
            byAliasLower.putIfAbsent(alias, def);
        }
        if (!categoryOrder.contains(category)) {
            categoryOrder.add(category);
        }
    }

    /**
     * Builds a token-boundary regex that prevents false substring matches such as
     * matching "C" inside "CSS", "C++", "C#", "Docker", "React", or "Objective-C",
     * and prevents "Spring" from falsely matching "Spring Boot" or calendar terms
     * such as "Spring 2024" / "Spring Semester".
     */
    public static Pattern compileBoundaryPattern(String alias) {
        String normalizedAlias = alias.toLowerCase(Locale.ROOT).trim();
        String escaped = Pattern.quote(normalizedAlias);
        String leftBoundary = "(?:^|(?<![a-z0-9_+#.-]))";
        String rightBoundary = "(?:$|(?![a-z0-9_+#-]|\\.[a-z0-9]))";

        if ("spring".equals(normalizedAlias)) {
            leftBoundary = "(?:^|(?<![a-z0-9_+#.-])(?<!\\bhot\\s)(?<!\\bpalm\\s)(?<!\\bearly\\s)(?<!\\blate\\s))";
            rightBoundary = "(?:$|(?![a-z0-9_+#-]|\\.[a-z0-9])"
                    + "(?!\\s*-?\\s*boot\\b)"
                    + "(?!\\s*-?\\s*security\\b)"
                    + "(?!\\s*-?\\s*data\\b)"
                    + "(?!\\s+(?:20\\d{2}|19\\d{2}|semester|term|quarter|break|cohort|session|internship|hackathon|hiring|drive|edition|campus|season|fest)\\b))";
        }
        return Pattern.compile(leftBoundary + escaped + rightBoundary, Pattern.CASE_INSENSITIVE);
    }

    public List<SkillDefinition> getAllDefinitions() {
        return Collections.unmodifiableList(definitions);
    }

    public List<String> getCategoryOrder() {
        return Collections.unmodifiableList(categoryOrder);
    }

    public Optional<SkillDefinition> resolve(String skillOrAlias) {
        if (skillOrAlias == null || skillOrAlias.isBlank()) {
            return Optional.empty();
        }
        String key = skillOrAlias.trim().toLowerCase(Locale.ROOT);
        SkillDefinition found = byCanonicalLower.get(key);
        if (found != null) {
            return Optional.of(found);
        }
        return Optional.ofNullable(byAliasLower.get(key));
    }

    public String getCategoryForSkill(String canonicalSkill) {
        return resolve(canonicalSkill)
                .map(SkillDefinition::category)
                .orElse("Other");
    }

    private void loadDefaults() {
        definitions.clear();
        byCanonicalLower.clear();
        byAliasLower.clear();
        categoryOrder.clear();

        registerSkill("Java", "Programming Languages",
                List.of("java", "core java", "java se", "j2se", "java 21", "java 17", "java 11", "java 8", "jdk", "j2ee", "jakarta ee"));
        registerSkill("Python", "Programming Languages", List.of("python", "python3", "py"));
        registerSkill("C", "Programming Languages", List.of("c"));
        registerSkill("C++", "Programming Languages", List.of("c++", "cpp"));
        registerSkill("C#", "Programming Languages", List.of("c#", "csharp", "c-sharp"));
        registerSkill("JavaScript", "Programming Languages", List.of("javascript", "js", "ecmascript"));
        registerSkill("TypeScript", "Programming Languages", List.of("typescript", "ts"));
        registerSkill("SQL", "Programming Languages", List.of("sql", "t-sql", "pl/sql"));

        registerSkill("Object-Oriented Programming (OOP)", "CS Fundamentals & Engineering",
                List.of("object-oriented programming", "object oriented programming", "oop", "oops"));
        registerSkill("Data Structures and Algorithms (DSA)", "CS Fundamentals & Engineering",
                List.of("data structures and algorithms", "data structures", "algorithms", "dsa"));
        registerSkill("Problem-solving", "CS Fundamentals & Engineering", List.of("problem-solving", "problem solving"));
        registerSkill("Debugging", "CS Fundamentals & Engineering", List.of("debugging", "debug", "troubleshooting"));

        registerSkill("HTML", "Web & Backend Development", List.of("html", "html5"));
        registerSkill("CSS", "Web & Backend Development", List.of("css", "css3"));
        registerSkill("React", "Web & Backend Development", List.of("react", "reactjs", "react.js"));
        registerSkill("Angular", "Web & Backend Development", List.of("angular", "angularjs"));
        registerSkill("Node.js", "Web & Backend Development", List.of("node.js", "nodejs", "node js"));
        registerSkill("Express.js", "Web & Backend Development", List.of("express.js", "expressjs", "express js"));
        registerSkill("Spring Framework", "Web & Backend Development", List.of("spring framework", "spring mvc", "spring"));
        registerSkill("Spring Boot", "Web & Backend Development", List.of("spring boot", "springboot", "spring-boot"));
        registerSkill("REST APIs", "Web & Backend Development", List.of("rest apis", "rest api", "restful api", "restful apis", "restful services"));
        registerSkill("JDBC", "Web & Backend Development", List.of("jdbc"));
        registerSkill("Hibernate", "Web & Backend Development", List.of("hibernate", "jpa"));
        registerSkill(".NET", "Web & Backend Development", List.of(".net", "dotnet", "asp.net"));

        registerSkill("MySQL", "Databases", List.of("mysql"));
        registerSkill("PostgreSQL", "Databases", List.of("postgresql", "postgres"));
        registerSkill("MongoDB", "Databases", List.of("mongodb", "mongo"));
        registerSkill("SQLite", "Databases", List.of("sqlite", "sqlite3"));
        registerSkill("Oracle", "Databases", List.of("oracle", "oracle db"));

        registerSkill("Machine Learning", "AI/ML", List.of("machine learning", "ml"));
        registerSkill("Deep Learning", "AI/ML", List.of("deep learning", "dl"));
        registerSkill("NLP", "AI/ML", List.of("nlp", "natural language processing"));
        registerSkill("Computer Vision", "AI/ML", List.of("computer vision", "opencv"));
        registerSkill("Pandas", "AI/ML", List.of("pandas"));
        registerSkill("NumPy", "AI/ML", List.of("numpy"));
        registerSkill("Scikit-learn", "AI/ML", List.of("scikit-learn", "sklearn", "scikit learn"));
        registerSkill("TensorFlow", "AI/ML", List.of("tensorflow", "tf"));
        registerSkill("PyTorch", "AI/ML", List.of("pytorch", "torch"));

        registerSkill("Git", "Tools, Build & Testing", List.of("git"));
        registerSkill("GitHub", "Tools, Build & Testing", List.of("github"));
        registerSkill("Maven", "Tools, Build & Testing", List.of("maven", "apache maven"));
        registerSkill("JUnit", "Tools, Build & Testing", List.of("junit", "junit 5", "junit5"));
        registerSkill("Mockito", "Tools, Build & Testing", List.of("mockito"));
        registerSkill("Docker", "Tools, Build & Testing", List.of("docker", "dockerfile"));
        registerSkill("AWS", "Tools, Build & Testing", List.of("aws", "amazon web services"));
        registerSkill("Linux", "Tools, Build & Testing", List.of("linux", "ubuntu"));
        registerSkill("VS Code", "Tools, Build & Testing", List.of("vs code", "vscode", "visual studio code"));
    }
}

