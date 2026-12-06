package com.resumeanalyzer.service;

import com.resumeanalyzer.entity.AnalysisHistoryEntity;
import com.resumeanalyzer.repository.AnalysisHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AnalysisHistoryTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AnalysisHistoryRepository historyRepository;

    @BeforeEach
    void cleanDatabase() {
        historyRepository.deleteAll();
    }

    @Test
    void matchAnalysisPersistsAnonymizedSummaryWithoutRawResumeTextAndSupportsDelete() throws Exception {
        String payload = """
                {
                  "jobTitle": "Java Backend Developer",
                  "jobDescription": "Looking for a Java Developer experienced in Java, SQL, Spring Boot, and Git.",
                  "resumeText": "John Doe Secret Street 42. Technical Skills: Java, SQL, Git. Built clean OOP console apps.",
                  "customResumeSkills": [],
                  "customJobSkills": []
                }
                """;

        mockMvc.perform(post("/api/matching/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobTitle").value("Java Backend Developer"));

        List<AnalysisHistoryEntity> saved = historyRepository.findTop20ByOrderByIdDesc();
        assertEquals(1, saved.size());
        AnalysisHistoryEntity entity = saved.get(0);
        assertEquals("Java Backend Developer", entity.getJobTitle());
        assertFalse(entity.getMatchedSkillsSummary().contains("Secret Street 42"));

        mockMvc.perform(get("/api/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].jobTitle").value("Java Backend Developer"))
                .andExpect(content().string(not(containsString("Secret Street 42"))));

        mockMvc.perform(get("/history"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Recent Analysis History")));

        mockMvc.perform(delete("/api/history/" + entity.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void deletingMissingHistoryEntryReturnsNotFoundAndClearRemovesAll() throws Exception {
        mockMvc.perform(delete("/api/history/999999"))
                .andExpect(status().isNotFound());

        String payload = """
                {
                  "jobTitle": "Software Engineer",
                  "jobDescription": "Java, SQL, Git developer required for backend APIs.",
                  "resumeText": "Experienced with Java, SQL, Git backend engineering.",
                  "customResumeSkills": [],
                  "customJobSkills": []
                }
                """;

        mockMvc.perform(post("/api/matching/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/history"))
                .andExpect(status().isNoContent());

        assertEquals(0, historyRepository.count());
    }
}
