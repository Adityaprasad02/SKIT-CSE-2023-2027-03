package com.cse03.backend.dto.response;

import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class JobMatchResponse {
    String jobTitle;
    List<ResumeMatch> matches;

    @Value
    @Builder
    public static class ResumeMatch {
        Long resumeId;
        String candidateName;
        double matchPercentage;
        List<String> matchedSkills;
        List<String> missingSkills;
    }
}
