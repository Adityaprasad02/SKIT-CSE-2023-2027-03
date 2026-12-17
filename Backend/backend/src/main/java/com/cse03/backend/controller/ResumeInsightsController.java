package com.cse03.backend.controller;

import com.cse03.backend.dto.request.JobRequirementsRequest;
import com.cse03.backend.dto.response.ResumeBenchmarkResponse;
import com.cse03.backend.dto.response.ResumeInsightsResponse;
import com.cse03.backend.dto.response.SkillGapResponse;
import com.cse03.backend.service.ResumeIntelligenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/resumes/{resumeId}")
@RequiredArgsConstructor
public class ResumeInsightsController {

    private final ResumeIntelligenceService resumeIntelligenceService;

    @GetMapping("/insights")
    public ResponseEntity<ResumeInsightsResponse> getInsights(@PathVariable Long resumeId) {
        return ResponseEntity.ok(resumeIntelligenceService.getInsights(resumeId));
    }

    @PostMapping("/insights/skill-gap")
    public ResponseEntity<SkillGapResponse> getSkillGap(
            @PathVariable Long resumeId,
            @Valid @RequestBody JobRequirementsRequest request) {
        return ResponseEntity.ok(resumeIntelligenceService.getSkillGap(resumeId, request));
    }

    @GetMapping("/benchmark")
    public ResponseEntity<ResumeBenchmarkResponse> getBenchmark(@PathVariable Long resumeId) {
        return ResponseEntity.ok(resumeIntelligenceService.getBenchmark(resumeId));
    }
}
