package com.cse03.backend.dto.response;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ResumeBenchmarkResponse {
    Long resumeId;
    double atsScore;
    double ownerAverageAtsScore;
    double differenceFromAverage;
    int baselineSampleSize;
}
