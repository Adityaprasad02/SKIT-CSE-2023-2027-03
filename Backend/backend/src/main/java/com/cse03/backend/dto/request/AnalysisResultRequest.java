package com.cse03.backend.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AnalysisResultRequest {

    @NotNull(message = "ATS score is required")
    @DecimalMin(value = "0.0", message = "ATS score must be at least 0")
    @DecimalMax(value = "100.0", message = "ATS score must not exceed 100")
    private Double atsScore;

    @NotNull(message = "Grammar score is required")
    @DecimalMin(value = "0.0", message = "Grammar score must be at least 0")
    @DecimalMax(value = "100.0", message = "Grammar score must not exceed 100")
    private Double grammarScore;

    @NotNull(message = "Structure score is required")
    @DecimalMin(value = "0.0", message = "Structure score must be at least 0")
    @DecimalMax(value = "100.0", message = "Structure score must not exceed 100")
    private Double structureScore;
}
