package com.cse03.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.util.List;
import lombok.Data;

@Data
public class JobRequirementsRequest {

    @NotBlank(message = "Job title is required")
    @Size(max = 200, message = "Job title must not exceed 200 characters")
    private String jobTitle;

    @NotEmpty(message = "At least one required skill is required")
    @Size(max = 100, message = "No more than 100 required skills are allowed")
    private List<@NotBlank @Size(max = 100) String> requiredSkills;

    @Min(value = 1, message = "Limit must be at least 1")
    @Max(value = 50, message = "Limit must not exceed 50")
    private Integer limit = 10;
}
