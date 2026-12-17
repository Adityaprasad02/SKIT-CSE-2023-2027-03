package com.cse03.backend.service;

import com.cse03.backend.dto.request.JobRequirementsRequest;
import com.cse03.backend.dto.request.ResumeProcessingRequest;
import com.cse03.backend.dto.response.JobMatchResponse;
import com.cse03.backend.dto.response.ResumeBenchmarkResponse;
import com.cse03.backend.dto.response.ResumeInsightsResponse;
import com.cse03.backend.dto.response.ResumeProcessingResponse;
import com.cse03.backend.dto.response.SkillGapResponse;
import com.cse03.backend.dto.response.ResumeResponse;

public interface ResumeIntelligenceService {

    ResumeResponse startProcessing(Long resumeId);

    ResumeProcessingResponse completeProcessing(Long resumeId, ResumeProcessingRequest request);

    ResumeResponse failProcessing(Long resumeId);

    ResumeInsightsResponse getInsights(Long resumeId);

    SkillGapResponse getSkillGap(Long resumeId, JobRequirementsRequest request);

    JobMatchResponse findJobMatches(JobRequirementsRequest request);

    ResumeBenchmarkResponse getBenchmark(Long resumeId);
}
