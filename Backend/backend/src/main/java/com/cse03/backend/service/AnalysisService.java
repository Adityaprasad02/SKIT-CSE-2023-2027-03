package com.cse03.backend.service;

import com.cse03.backend.dto.request.AnalysisRequest;
import com.cse03.backend.dto.request.AnalysisResultRequest;
import com.cse03.backend.dto.response.AnalysisResponse;
import com.cse03.backend.entity.enums.AnalysisStatus;
import org.springframework.stereotype.Service;

import java.util.List;


public interface AnalysisService {

    AnalysisResponse createAnalysis(
            Long resumeId,
            AnalysisRequest request
    );

    AnalysisResponse getAnalysisById(Long id);

    List<AnalysisResponse> getAnalysesByResume(Long resumeId);

    AnalysisResponse updateStatus(Long id, AnalysisStatus status);

    AnalysisResponse completeAnalysis(Long id, AnalysisResultRequest request);
}