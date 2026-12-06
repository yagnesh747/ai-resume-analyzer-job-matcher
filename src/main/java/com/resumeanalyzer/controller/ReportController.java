package com.resumeanalyzer.controller;

import com.resumeanalyzer.dto.ReportRequest;
import com.resumeanalyzer.exception.ValidationException;
import com.resumeanalyzer.service.ReportIntegrityService;
import com.resumeanalyzer.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

/**
 * REST endpoint for generating and downloading integrity-verified PDF matching reports.
 */
@RestController
@RequestMapping("/api/report")
public class ReportController {

    private final ReportService reportService;
    private final ReportIntegrityService reportIntegrityService;

    public ReportController(ReportService reportService, ReportIntegrityService reportIntegrityService) {
        this.reportService = reportService;
        this.reportIntegrityService = reportIntegrityService;
    }

    @PostMapping(value = "/download", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> downloadPdfReport(@Valid @RequestBody ReportRequest request) {
        if (!reportIntegrityService.verify(request)) {
            throw new ValidationException(
                    "Invalid or tampered report payload signature. Please re-run analysis before downloading the PDF."
            );
        }

        byte[] pdfBytes = reportService.generatePdfReport(request);

        String safeTitle = request.jobTitle()
                .replaceAll("[^a-zA-Z0-9\\-_]+", "-")
                .replaceAll("^-|-$", "")
                .toLowerCase(Locale.ROOT);
        String filename = (safeTitle.isBlank() ? "resume-match-report" : safeTitle + "-match-report") + ".pdf";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());
        headers.setContentLength(pdfBytes.length);

        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }
}
