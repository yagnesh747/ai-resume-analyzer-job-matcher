package com.resumeanalyzer.controller;

import com.resumeanalyzer.exception.ValidationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Serves synthetic sample resumes and job descriptions from sample-data/ for live demonstration.
 */
@RestController
@RequestMapping("/api/samples")
public class SampleDataController {

    private record RoleSample(String jobTitle, String resumeFile, String jdFile, String fallbackResume, String fallbackJd) {
    }

    private static final Map<String, RoleSample> SAMPLES = Map.of(
            "java", new RoleSample(
                    "Java Developer",
                    "java-developer-resume.txt",
                    "java-developer-jd.txt",
                    "Aarav Sharma - Java Backend Developer\nSkills: Java, Spring Boot, REST APIs, SQL, PostgreSQL, MySQL, MongoDB, Git, GitHub, Docker, AWS, Linux.",
                    "Senior Java Backend Developer requiring Java, Spring Boot, REST APIs, SQL, PostgreSQL, MySQL, MongoDB, Docker, Git, GitHub, AWS, and Linux."
            ),
            "python", new RoleSample(
                    "Python Backend & Automation Developer",
                    "python-developer-resume.txt",
                    "python-developer-jd.txt",
                    "Meera Nair - Python Developer\nSkills: Python, SQL, Pandas, NumPy, Scikit-learn, REST APIs, PostgreSQL, SQLite, MySQL, Git, GitHub, Linux, Docker.",
                    "Python Backend & Automation Developer requiring Python, REST APIs, SQL, PostgreSQL, MySQL, Pandas, NumPy, Docker, AWS, Linux, Git, and GitHub."
            ),
            "fullstack", new RoleSample(
                    "Full Stack Developer (React & Node.js)",
                    "fullstack-developer-resume.txt",
                    "fullstack-developer-jd.txt",
                    "Rohan Verma - Full Stack Developer\nSkills: JavaScript, TypeScript, HTML, CSS, React, Angular, Node.js, Express.js, REST APIs, MongoDB, PostgreSQL, Git, GitHub, Docker.",
                    "Full Stack Developer requiring JavaScript, TypeScript, HTML, CSS, React, Node.js, Express.js, REST APIs, MongoDB, PostgreSQL, SQL, Git, GitHub, Docker, and AWS."
            ),
            "aiml", new RoleSample(
                    "AI / Machine Learning Engineer (NLP)",
                    "aiml-engineer-resume.txt",
                    "aiml-engineer-jd.txt",
                    "Ananya Iyer - AI/ML Engineer\nSkills: Python, SQL, Machine Learning, Deep Learning, NLP, Pandas, NumPy, Scikit-learn, TensorFlow, PyTorch, PostgreSQL, Docker, Linux, AWS, Git, GitHub.",
                    "AI / Machine Learning Engineer requiring Python, SQL, Machine Learning, Deep Learning, NLP, Pandas, NumPy, Scikit-learn, TensorFlow, PyTorch, Docker, Git, GitHub, Linux, AWS, and REST APIs."
            )
    );

    @GetMapping("/{role}")
    public ResponseEntity<Map<String, String>> getSample(@PathVariable String role) {
        RoleSample sample = SAMPLES.get(role.toLowerCase());
        if (sample == null) {
            throw new ValidationException("Unknown sample profile: " + role);
        }
        String resumeText = readSampleFile(sample.resumeFile(), sample.fallbackResume());
        String jobDescription = readSampleFile(sample.jdFile(), sample.fallbackJd());

        return ResponseEntity.ok(Map.of(
                "role", role.toLowerCase(),
                "jobTitle", sample.jobTitle(),
                "resumeText", resumeText,
                "jobDescription", jobDescription
        ));
    }

    private String readSampleFile(String filename, String fallback) {
        Path path = Path.of("sample-data", filename);
        if (Files.exists(path)) {
            try {
                return Files.readString(path, StandardCharsets.UTF_8);
            } catch (IOException ignored) {
                return fallback;
            }
        }
        return fallback;
    }
}

