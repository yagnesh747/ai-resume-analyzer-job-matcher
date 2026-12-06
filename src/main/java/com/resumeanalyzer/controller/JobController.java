package com.resumeanalyzer.controller;

import com.resumeanalyzer.dto.JobValidationRequest;
import com.resumeanalyzer.dto.JobValidationResponse;
import com.resumeanalyzer.service.JobService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for validating and preprocessing target job titles and descriptions.
 */
@RestController
@RequestMapping("/api/job")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @PostMapping(value = "/validate", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<JobValidationResponse> validateJob(@Valid @RequestBody JobValidationRequest request) {
        JobValidationResponse response = jobService.validateAndPrepare(request.jobTitle(), request.jobDescription());
        return ResponseEntity.ok(response);
    }
}

