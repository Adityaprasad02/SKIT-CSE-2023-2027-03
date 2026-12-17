package com.cse03.backend.controller;

import com.cse03.backend.exception.GlobalExceptionHandler;
import com.cse03.backend.service.ResumeIntelligenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.mock;

class ResumeProcessingControllerValidationTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new ResumeProcessingController(mock(ResumeIntelligenceService.class)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldRejectBlankExtractedSkills() throws Exception {
        mockMvc.perform(post("/api/v1/resumes/7/processing/result")
                        .contentType(APPLICATION_JSON)
                        .content("{\"skills\":[\" \"]}"))
                .andExpect(status().isBadRequest());
    }
}
