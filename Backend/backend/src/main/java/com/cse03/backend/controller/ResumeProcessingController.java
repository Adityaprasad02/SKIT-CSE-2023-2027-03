package com.cse03.backend.controller;

import com.cse03.backend.dto.request.ResumeProcessingRequest;
import com.cse03.backend.dto.response.ResumeProcessingResponse;
import com.cse03.backend.dto.response.ResumeResponse;
import com.cse03.backend.service.ResumeIntelligenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/resumes/{resumeId}/processing")
@RequiredArgsConstructor
public class ResumeProcessingController {

    private final ResumeIntelligenceService resumeIntelligenceService;

    @PostMapping
    public ResponseEntity<ResumeResponse> startProcessing(@PathVariable Long resumeId) {
        return ResponseEntity.accepted().body(resumeIntelligenceService.startProcessing(resumeId));
    }

    @PostMapping("/result")
    public ResponseEntity<ResumeProcessingResponse> completeProcessing(
            @PathVariable Long resumeId,
            @Valid @RequestBody ResumeProcessingRequest request) {
        return ResponseEntity.ok(resumeIntelligenceService.completeProcessing(resumeId, request));
    }

    @PostMapping("/failure")
    public ResponseEntity<ResumeResponse> failProcessing(@PathVariable Long resumeId) {
        return ResponseEntity.ok(resumeIntelligenceService.failProcessing(resumeId));
    }
}
