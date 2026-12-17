package com.cse03.backend.controller;


import com.cse03.backend.dto.request.AnalysisRequest;
import com.cse03.backend.dto.request.AnalysisResultRequest;
import com.cse03.backend.dto.request.AnalysisStatusRequest;
import com.cse03.backend.dto.response.AnalysisResponse;
import com.cse03.backend.dto.response.ApiResponse;
import com.cse03.backend.service.AnalysisService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AnalysisController {

    private final AnalysisService analysisService;

    @PostMapping("/resumes/{resumeId}/analyses")
    public ResponseEntity<ApiResponse<AnalysisResponse>> createAnalysis (
            @PathVariable Long resumeId ,
            @Valid @RequestBody AnalysisRequest request ) {

        AnalysisResponse response =
                analysisService.createAnalysis ( resumeId , request );

        return ResponseEntity
                .status ( HttpStatus.CREATED )
                .body (
                        ApiResponse.success (
                                "Analysis created successfully" ,
                                response
                        )
                );
    }


    @GetMapping("/analyses/{id}")
    public ResponseEntity<ApiResponse<AnalysisResponse>> getAnalysisById (
            @PathVariable Long id ) {

        AnalysisResponse response =
                analysisService.getAnalysisById ( id );

        return ResponseEntity.ok (
                ApiResponse.success (
                        "Analysis fetched successfully" ,
                        response
                )
        );
    }

    @GetMapping("/resumes/{resumeId}/analyses")
    public ResponseEntity<ApiResponse<List<AnalysisResponse>>> getAnalysesByResume (
            @PathVariable Long resumeId ) {

        List<AnalysisResponse> responses =
                analysisService.getAnalysesByResume ( resumeId );

        return ResponseEntity.ok (
                ApiResponse.success (
                        "Analyses fetched successfully" ,
                        responses
                )
        );
    }

    @PatchMapping("/analyses/{id}/status")
    public ResponseEntity<ApiResponse<AnalysisResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody AnalysisStatusRequest request) {
        AnalysisResponse response = analysisService.updateStatus(id, request.getStatus());
        return ResponseEntity.ok(ApiResponse.success("Analysis status updated successfully", response));
    }

    @PatchMapping("/analyses/{id}/result")
    public ResponseEntity<ApiResponse<AnalysisResponse>> completeAnalysis(
            @PathVariable Long id,
            @Valid @RequestBody AnalysisResultRequest request) {
        AnalysisResponse response = analysisService.completeAnalysis(id, request);
        return ResponseEntity.ok(ApiResponse.success("Analysis completed successfully", response));
    }
    
}
