package com.cse03.backend.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;

@Data
public class ResumeProcessingRequest {

    @NotEmpty(message = "At least one extracted skill is required")
    @Size(max = 100, message = "No more than 100 extracted skills are allowed")
    private List<@NotBlank @Size(max = 100) String> skills;
}
