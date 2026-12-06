package com.resumeanalyzer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the AI Resume Analyzer and Job Matcher application.
 *
 * <p>All resume processing occurs strictly in memory with zero permanent persistence
 * of uploaded documents or personal resume content.</p>
 */
@SpringBootApplication
public class ResumeAnalyzerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ResumeAnalyzerApplication.class, args);
    }
}

