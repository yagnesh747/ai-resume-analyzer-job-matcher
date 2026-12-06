package com.resumeanalyzer.controller;

import com.resumeanalyzer.dto.ResumeTextRequest;
import com.resumeanalyzer.dto.ResumeUploadResponse;
import com.resumeanalyzer.service.ResumeService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST endpoints for in-memory PDF/DOCX resume upload and manual resume text preprocessing.
 */
@RestController
@RequestMapping("/api/resume")
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResumeUploadResponse> uploadResume(@RequestParam("file") MultipartFile file) {
        ResumeUploadResponse response = resumeService.processUploadedResume(file);
        return ResponseEntity.ok(response);
    }

    @PostMapping(value = "/analyze-text", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ResumeUploadResponse> analyzeManualText(@Valid @RequestBody ResumeTextRequest request) {
        ResumeUploadResponse response = resumeService.processManualResumeText(request.text());
        return ResponseEntity.ok(response);
    }
}

