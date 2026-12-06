package com.resumeanalyzer.ml;

import com.resumeanalyzer.dto.MatchingResponse;
import com.resumeanalyzer.preprocessing.TextPreprocessor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MatchingEngineTest {

    private TextPreprocessor preprocessor;
    private SkillDictionary skillDictionary;
    private SkillExtractor skillExtractor;
    private KeywordExtractor keywordExtractor;
    private SkillMatcher skillMatcher;
    private TfIdfMatcher tfIdfMatcher;
    private MatchingEngine matchingEngine;

    @BeforeEach
    void setUp() {
        preprocessor = new TextPreprocessor();
        skillDictionary = new SkillDictionary();
        skillExtractor = new SkillExtractor(skillDictionary, preprocessor);
        keywordExtractor = new KeywordExtractor(preprocessor);
        skillMatcher = new SkillMatcher();
        tfIdfMatcher = new TfIdfMatcher(keywordExtractor, new CosineSimilarity());
        matchingEngine = new MatchingEngine(
                preprocessor, skillExtractor, keywordExtractor, skillMatcher, tfIdfMatcher
        );
    }

    @Test
    void allRequiredSkillsMatchedYields100PercentSkillMatch() {
        String resume = "Built backend systems using Java, Spring Boot, REST APIs, PostgreSQL, and Docker.";
        String jd = "Seeking a developer with Java, Spring Boot, REST APIs, PostgreSQL, and Docker.";

        MatchingResponse res = matchingEngine.analyze("Java Developer", jd, resume, null, null);

        assertEquals(100.0, res.skillMatchScore());
        assertEquals(5, res.matchedSkillCount());
        assertEquals(5, res.totalJobSkills());
        assertTrue(res.skillsNotDetected().isEmpty());
        assertTrue(res.combinedScore() > 70.0);
        assertEquals(5, res.matchedSkillsWithEvidence().size());
    }

    @Test
    void partialSkillsMatchedCalculatesExactCombinedScore() {
        String resume = "Experienced in Python and SQL for data analysis.";
        String jd = "Required skills: Python, SQL, Docker, AWS.";

        MatchingResponse res = matchingEngine.analyze("Python Developer", jd, resume, null, null);

        assertEquals(50.0, res.skillMatchScore());
        assertEquals(List.of("Python", "SQL"), res.matchedSkills());
        assertEquals(List.of("Docker", "AWS"), res.skillsNotDetected());

        double expectedCombined = Math.round(((50.0 * 0.70) + (res.textSimilarityScore() * 0.30)) * 100.0) / 100.0;
        assertEquals(expectedCombined, res.combinedScore());
    }

    @Test
    void noMatchingSkillsYieldsZeroSkillScoreAndSafeSuggestions() {
        String resume = "Graphic designer experienced with Adobe Photoshop and branding.";
        String jd = "Looking for Java, Spring Boot, PostgreSQL, and Docker.";

        MatchingResponse res = matchingEngine.analyze("Java Developer", jd, resume, null, null);

        assertEquals(0.0, res.skillMatchScore());
        assertEquals(0, res.matchedSkillCount());
        assertEquals(4, res.skillsNotDetected().size());
        assertTrue(res.improvementSuggestions().stream()
                .anyMatch(s -> s.toLowerCase().contains("not detected")));
    }

    @Test
    void duplicateSkillsAreDeduplicated() {
        String text = "Java, Java, java, Spring Boot, Spring Boot, springboot, SQL, SQL";
        List<String> extracted = skillExtractor.extractSkills(text);

        assertEquals(List.of("Java", "SQL", "Spring Boot"), extracted);
    }

    @Test
    void technicalAliasesResolveToCanonicalNames() {
        String text = "Worked with JS, NodeJS, Sklearn, Postgres, Mongo, ML, NLP, VSCode, and ASP.NET.";
        List<String> extracted = skillExtractor.extractSkills(text);

        assertTrue(extracted.contains("JavaScript"));
        assertTrue(extracted.contains("Node.js"));
        assertTrue(extracted.contains("Scikit-learn"));
        assertTrue(extracted.contains("PostgreSQL"));
        assertTrue(extracted.contains("MongoDB"));
        assertTrue(extracted.contains("Machine Learning"));
        assertTrue(extracted.contains("NLP"));
        assertTrue(extracted.contains("VS Code"));
        assertTrue(extracted.contains(".NET"));
    }

    @Test
    void boundarySafetyPreventsFalseMatchesForCAndSql() {
        String textWithoutC = "Built UI with HTML, CSS, React, Docker, Oracle, Scikit-learn, and VS Code using MySQL and PostgreSQL.";
        List<String> extracted = skillExtractor.extractSkills(textWithoutC);

        assertFalse(extracted.contains("C"), "Should NOT detect C inside CSS, React, Docker, Oracle, Scikit-learn, or VS Code");
        assertFalse(extracted.contains("SQL"), "Should NOT detect standalone SQL inside MySQL or PostgreSQL");
        assertTrue(extracted.contains("CSS"));
        assertTrue(extracted.contains("React"));
        assertTrue(extracted.contains("Docker"));
        assertTrue(extracted.contains("MySQL"));
        assertTrue(extracted.contains("PostgreSQL"));

        String textWithCCppCSharpDotNet = "Proficient in C, C++, C#, and .NET Core; also wrote C/C++ embedded modules.";
        List<String> edgeExtracted = skillExtractor.extractSkills(textWithCCppCSharpDotNet);
        assertTrue(edgeExtracted.contains("C"));
        assertTrue(edgeExtracted.contains("C++"));
        assertTrue(edgeExtracted.contains("C#"));
        assertTrue(edgeExtracted.contains(".NET"));
    }

    @Test
    void emptyResumeAndEmptyJobDescriptionHandledWithoutErrors() {
        MatchingResponse res = matchingEngine.analyze("Developer", "", "", null, null);

        assertEquals(0.0, res.skillMatchScore());
        assertEquals(0.0, res.textSimilarityScore());
        assertEquals(0.0, res.combinedScore());
        assertTrue(res.matchedSkills().isEmpty());
        assertTrue(res.disclaimer().toLowerCase().contains("not a hiring probability"));
    }

    @Test
    void jobDescriptionWithFewKeywordsAndNoDictionarySkillsHandledGracefully() {
        String resume = "Software engineer experienced in building backend web services and automation tools.";
        String jd = "Collaborative problem solver needed for technical product delivery.";

        MatchingResponse res = matchingEngine.analyze("Software Engineer", jd, resume, null, null);

        assertEquals(0, res.totalJobSkills());
        assertEquals(0.0, res.skillMatchScore());
        assertTrue(res.combinedScore() >= 0.0);
        assertTrue(res.improvementSuggestions().stream()
                .anyMatch(s -> s.toLowerCase().contains("no technical dictionary skills were detected")));
    }

    @Test
    void tfidfIdenticalTextsReturn100AndDisjointReturnZero() {
        String doc = "Java Spring Boot microservices PostgreSQL Docker";
        assertEquals(100.0, tfIdfMatcher.calculateSimilarityPercentage(doc, doc));
        assertEquals(0.0, tfIdfMatcher.calculateSimilarityPercentage("alpha beta gamma", "delta epsilon zeta"));
    }

    @Test
    void javaDeveloperJdExtractsComprehensiveSkillsWithoutDuplicates() {
        String jdCoreJavaAndJava = """
                Role: Java Developer
                Required Skills: Java, Core Java, Object-Oriented Programming (OOP), Data Structures and Algorithms (DSA),
                SQL, MySQL, HTML, CSS, JS, Spring Boot, RESTful Services, JDBC, Hibernate,
                Git, GitHub, Maven, JUnit, Problem-solving, Debugging.
                Must also have experience with OOP, DSA, Core Java, and JavaScript web modules.
                """;

        List<String> extracted = skillExtractor.extractSkills(jdCoreJavaAndJava);

        List<String> expected = List.of(
                "Java", "JavaScript", "SQL",
                "Object-Oriented Programming (OOP)", "Data Structures and Algorithms (DSA)",
                "Problem-solving", "Debugging",
                "HTML", "CSS", "Spring Boot", "REST APIs", "JDBC", "Hibernate",
                "MySQL", "Git", "GitHub", "Maven", "JUnit"
        );

        for (String skill : expected) {
            assertTrue(extracted.contains(skill), "Expected JD skill to be extracted: " + skill);
        }
        assertFalse(extracted.contains("Core Java"),
                "Core Java must normalize to canonical 'Java' rather than counting as a second independent skill");
        assertEquals(18, extracted.size(), "Expected 18 unique canonical skills");
        assertEquals(extracted.stream().distinct().count(), extracted.size(),
                "Extracted JD skills must not contain duplicates");
    }

    @Test
    void resumeSkillsExtractedAcrossSectionsWithExactSectionAndSentenceEvidence() {
        String resume = """
                TECHNICAL SKILLS
                Languages & DB: Core Java, OOP, DSA, MySQL, JDBC, Hibernate
                PROJECTS
                Built an e-commerce backend using Spring Boot, RESTful Services, and Maven.
                INTERNSHIP EXPERIENCE
                Implemented backend modules, unit tested with JUnit 5, debugged defects.
                WORK EXPERIENCE
                Collaborated with Git and GitHub workflows and problem-solving reviews.
                CERTIFICATIONS
                Oracle Certified Foundation in SQL, HTML, CSS, and JS.
                """;
        String jd = "Seeking Java, Spring Framework, REST APIs, MySQL, Git, Docker.";

        MatchingResponse res = matchingEngine.analyze("Java Developer", jd, resume, null, null);

        assertTrue(res.matchedSkills().contains("Java"));
        assertFalse(res.matchedSkills().contains("Spring Framework"),
                "Spring Framework was NOT explicitly stated in resume (only Spring Boot was); it must be inferred, not explicit");
        assertTrue(res.matchedSkills().contains("REST APIs"));
        assertTrue(res.matchedSkills().contains("MySQL"));
        assertTrue(res.matchedSkills().contains("Git"));
        assertEquals(1, res.inferredSkillCount());
        assertEquals("Spring Framework", res.inferredSkills().get(0).skill());
        assertEquals("Spring Boot", res.inferredSkills().get(0).inferredFrom());
        assertEquals("Projects", res.inferredSkills().get(0).section());
        assertEquals(List.of("Docker"), res.skillsNotDetected());
        assertEquals(6, res.totalJobSkills());
        assertEquals(4, res.matchedSkillCount());

        var javaEvidence = res.matchedSkillsWithEvidence().stream()
                .filter(e -> "Java".equals(e.skill()))
                .findFirst().orElseThrow();
        assertEquals("EXPLICIT", javaEvidence.matchType());
        assertEquals("Technical Skills", javaEvidence.section());
        assertTrue(javaEvidence.evidenceSnippet().contains("Core Java"));
    }

    @Test
    void userResumeWithoutSpringHibernateJdbcMysqlMavenJunitHasZeroFalsePositives() {
        String resume = """
                SUMMARY
                Computer Science student focused on backend logic and clean software design.

                TECHNICAL SKILLS
                Programming Languages: Java, SQL, JavaScript, HTML, CSS
                Core Concepts: OOP, DSA, Debugging
                Version Control: Git, GitHub

                PROJECTS
                Student Grade Portal - Implemented console algorithms in Java using OOP and DSA principles.
                Debugged SQL queries and built HTML, CSS, and JavaScript interactive pages.
                """;

        String javaDeveloperJd = """
                Job Title: Java Developer
                Requirements: Core Java, Java, Object-Oriented Programming (OOP), Data Structures and Algorithms (DSA),
                SQL, MySQL, HTML, CSS, JavaScript, Spring Boot, REST APIs, JDBC, Hibernate,
                Git, GitHub, Maven, JUnit, Problem-solving, Debugging.
                """;

        MatchingResponse res = matchingEngine.analyze("Java Developer", javaDeveloperJd, resume, null, null);

        assertEquals(18, res.totalJobSkills(), "Java + Core Java must count as 1 canonical skill (18 total)");
        assertEquals(10, res.matchedSkillCount());
        assertEquals(0, res.inferredSkillCount());
        assertEquals(55.56, res.skillMatchScore());

        List<String> forbiddenFalsePositives = List.of(
                "Spring Boot", "REST APIs", "JDBC", "Hibernate", "MySQL", "Maven", "JUnit", "Problem-solving"
        );
        for (String absentSkill : forbiddenFalsePositives) {
            assertFalse(res.matchedSkills().contains(absentSkill),
                    "Absent skill must NEVER be marked as matched: " + absentSkill);
            assertTrue(res.skillsNotDetected().contains(absentSkill),
                    "Absent skill must be listed in skillsNotDetected: " + absentSkill);
        }

        // Verify evidence comes strictly from supplied resume sentences and never references absent JD skills
        for (var ev : res.matchedSkillsWithEvidence()) {
            assertEquals("EXPLICIT", ev.matchType());
            assertFalse(ev.evidenceSnippet().contains("Hibernate"));
            assertFalse(ev.evidenceSnippet().contains("Spring Boot"));
        }

        // Manual user confirmation: user removes JavaScript and adds Maven
        MatchingResponse edited = matchingEngine.analyze(
                "Java Developer",
                javaDeveloperJd,
                resume,
                List.of("Java", "SQL", "HTML", "CSS", "OOP", "DSA", "Git", "GitHub", "Debugging", "Maven"),
                null
        );
        assertTrue(edited.matchedSkills().contains("Maven"));
        assertTrue(edited.manuallyConfirmedSkills().contains("Maven"));
        assertFalse(edited.explicitlyMatchedSkills().contains("Maven"));
        assertFalse(edited.matchedSkills().contains("JavaScript"));
        var mavenEvidence = edited.matchedSkillsWithEvidence().stream()
                .filter(e -> "Maven".equals(e.skill()))
                .findFirst().orElseThrow();
        assertEquals("USER_CONFIRMED", mavenEvidence.matchType());
        assertEquals("Manual Review", mavenEvidence.section());

        // Check Section 7 smart suggestion rules (Java + OOP strength, SQL vs MySQL distinction, missing Spring Boot)
        assertTrue(res.improvementSuggestions().stream()
                .anyMatch(s -> s.toLowerCase().contains("sql vs. mysql distinction")));
        assertTrue(res.improvementSuggestions().stream()
                .anyMatch(s -> s.toLowerCase().contains("core java & oop strengths")));
        assertTrue(res.improvementSuggestions().stream()
                .anyMatch(s -> s.contains("Spring Boot was not detected")));

        // Clearing all reviewed skills must be respected (0 matches, not overridden by auto-extraction)
        MatchingResponse cleared = matchingEngine.analyze(
                "Java Developer",
                javaDeveloperJd,
                resume,
                List.of(),
                null
        );
        assertEquals(0, cleared.matchedSkillCount());
        assertEquals(0.0, cleared.skillMatchScore());
    }

    @Test
    void inferredSkillsSeparateFromExplicitAndCalendarSpringDoesNotFalseMatch() {
        String resume = """
                EXPERIENCE
                Spring 2024 Internship - Worked with MySQL queries and hosted code on GitHub.
                """;
        String jd = "Requires Spring Framework, SQL, Git, Hibernate.";

        MatchingResponse res = matchingEngine.analyze("Backend Intern", jd, resume, null, null);

        assertEquals(0, res.matchedSkillCount(), "'Spring 2024' must NOT trigger Spring Framework explicitly");
        assertEquals(2, res.inferredSkillCount(), "SQL (from MySQL) and Git (from GitHub) should be inferred separately");
        assertTrue(res.skillsNotDetected().contains("Spring Framework"));
        assertTrue(res.skillsNotDetected().contains("Hibernate"));
        assertEquals(0.0, res.skillMatchScore());
    }

    @Test
    void multiRoleScenariosPythonFrontendAndAiMlWorkAccurately() {
        String pythonJd = "Looking for Python Developer with Python, Django, FastAPI, PostgreSQL, SQL, REST APIs, Docker, Git.";
        String pythonResume = "Python engineer skilled in Python, Django, REST APIs, SQL, PostgreSQL, Git.";
        MatchingResponse pyRes = matchingEngine.analyze("Python Developer", pythonJd, pythonResume, null, null);
        assertEquals(8, pyRes.totalJobSkills());
        assertEquals(6, pyRes.matchedSkillCount());
        assertEquals(75.0, pyRes.skillMatchScore());
        assertTrue(pyRes.skillsNotDetected().containsAll(List.of("FastAPI", "Docker")));

        String frontendJd = "Frontend Developer needed: HTML, CSS, JavaScript, TypeScript, React, Git, REST APIs.";
        String frontendResume = "UI Developer experienced in HTML5, CSS3, JS, ReactJS, TypeScript, Git.";
        MatchingResponse feRes = matchingEngine.analyze("Frontend Developer", frontendJd, frontendResume, null, null);
        assertEquals(7, feRes.totalJobSkills());
        assertEquals(6, feRes.matchedSkillCount());
        assertEquals(List.of("REST APIs"), feRes.skillsNotDetected());

        String aimlJd = "AI/ML Engineer: Python, Machine Learning, Deep Learning, NLP, Pandas, NumPy, Scikit-learn, TensorFlow, PyTorch.";
        String aimlResume = "ML Researcher proficient in Python, ML, NLP, Pandas, NumPy, Sklearn.";
        MatchingResponse mlRes = matchingEngine.analyze("AI/ML Engineer", aimlJd, aimlResume, null, null);
        assertEquals(9, mlRes.totalJobSkills());
        assertEquals(6, mlRes.matchedSkillCount());
        assertTrue(mlRes.skillsNotDetected().containsAll(List.of("Deep Learning", "TensorFlow", "PyTorch")));
    }

    @Test
    void tfidfSimilarityRecognizesSynonymsStemmingAndFiltersHrBoilerplate() {
        String resume = """
                Experienced backend engineer building scalable web services and microservices.
                Developed Core Java modules using Object-Oriented Programming, Spring Boot, and RESTful Services.
                Designed SQL and MySQL queries with JDBC and Hibernate; automated builds with Maven and JUnit tests.
                Collaborated via Git and GitHub while debugging production issues.
                """;
        String jd = """
                We are looking for a dynamic team player and self-starter with excellent communication skills.
                Responsibilities include building scalable backend services and microservices modules.
                Required: Core Java, OOP, Spring Boot, REST APIs, SQL, MySQL, JDBC, Hibernate, Maven, JUnit, Git, GitHub, debug.
                Equal opportunity employer offering competitive salary and fast-paced growth.
                """;

        double sim = tfIdfMatcher.calculateSimilarityPercentage(resume, jd);
        assertTrue(sim > 45.0 && sim < 100.0,
                "Improved TF-IDF similarity should reflect genuine technical alignment (>45%) rather than low noise, was: " + sim);

        double unrelatedSim = tfIdfMatcher.calculateSimilarityPercentage(
                resume,
                "Pastry chef experienced in sourdough baking, cake decorating, kitchen inventory, and culinary hygiene."
        );
        assertTrue(unrelatedSim < 15.0, "Unrelated documents must still score low (<15%), was: " + unrelatedSim);
    }

    @Test
    void exactUserJobTitleIsPreservedNeverGuessed() {
        String customTitle = "Associate Software Engineer - Java & Cloud (WeIntern 2026)";
        MatchingResponse res = matchingEngine.analyze(
                customTitle,
                "Requires Python, Django, Docker.",
                "Experienced in Adobe Photoshop and UI illustration.",
                null,
                null
        );
        assertEquals(customTitle, res.jobTitle());
    }

    @Test
    void computerVisionDetectsSynonymsWithoutFalseMatchOnCvAbbreviation() {
        String cvText = "Curriculum Vitae (CV): Experienced in backend web services and Java.";
        assertFalse(skillExtractor.extractSkills(cvText).contains("Computer Vision"),
                "'CV' meaning Curriculum Vitae must NOT trigger Computer Vision");

        String realCvProject = "Built object detection pipelines with Python, OpenCV, Computer Vision, and PyTorch.";
        List<String> detected = skillExtractor.extractSkills(realCvProject);
        assertTrue(detected.contains("Computer Vision"));
        assertTrue(detected.contains("Python"));
        assertTrue(detected.contains("PyTorch"));
    }

    @Test
    void springFalsePositivesBlockedAndNewJavaBackendSkillsDetected() {
        String nonFrameworkSpringText = "Attended Spring Hackathon 2025, Spring Internship Drive, and Palm Springs workshop.";
        List<String> falseSpring = skillExtractor.extractSkills(nonFrameworkSpringText);
        assertFalse(falseSpring.contains("Spring Framework"),
                "Seasonal/event 'Spring' phrases must NOT falsely trigger Spring Framework");

        String javaBackendResume = """
                Core Java developer skilled in Collections Framework, Multithreading, Exception Handling,
                Servlets, JSP, Spring Security, Spring Data JPA, Microservices, Gradle, Postman, JSON, Kubernetes, CI/CD.
                """;
        List<String> extracted = skillExtractor.extractSkills(javaBackendResume);
        for (String skill : List.of("Java", "Collections Framework", "Multithreading", "Exception Handling",
                "Servlets", "JSP", "Spring Security", "Spring Data JPA", "Microservices", "Gradle", "Postman",
                "JSON", "Kubernetes", "CI/CD")) {
            assertTrue(extracted.contains(skill), "Expected Java backend skill to be extracted: " + skill);
        }
    }
}

