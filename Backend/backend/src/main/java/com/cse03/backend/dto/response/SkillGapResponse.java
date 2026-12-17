package com.cse03.backend.dto.response;

import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class SkillGapResponse {
    Long resumeId;
    List<String> matchedSkills;
    List<String> missingSkills;
    double matchPercentage;
}
