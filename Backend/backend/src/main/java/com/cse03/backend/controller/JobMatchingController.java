package com.cse03.backend.controller;

import com.cse03.backend.dto.request.JobRequirementsRequest;
import com.cse03.backend.dto.response.JobMatchResponse;
import com.cse03.backend.service.ResumeIntelligenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/jobs")
@RequiredArgsConstructor
public class JobMatchingController {

    private final ResumeIntelligenceService resumeIntelligenceService;

    @PostMapping("/matches")
    public ResponseEntity<JobMatchResponse> findMatches(
            @Valid @RequestBody JobRequirementsRequest request) {
        return ResponseEntity.ok(resumeIntelligenceService.findJobMatches(request));
    }
}
