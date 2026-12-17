package com.cse03.backend.dto.response;

import com.cse03.backend.entity.enums.ResumeStatus;
import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ResumeInsightsResponse {
    Long resumeId;
    ResumeStatus status;
    List<String> skills;
    AnalysisResponse latestAnalysis;
}
