package com.cse03.backend.service.impl;

import com.cse03.backend.dto.request.AnalysisRequest;
import com.cse03.backend.dto.request.AnalysisResultRequest;
import com.cse03.backend.dto.response.AnalysisResponse;
import com.cse03.backend.entity.AnalysisResult;
import com.cse03.backend.entity.Resume;
import com.cse03.backend.entity.enums.AnalysisStatus;
import com.cse03.backend.exception.InvalidStateException;
import com.cse03.backend.exception.DBException;
import com.cse03.backend.exception.ResourceNotFoundException;
import com.cse03.backend.repository.AnalysisResultRepository;
import com.cse03.backend.repository.ResumeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class AnalysisServiceImplTest {

    @Mock
    private AnalysisResultRepository analysisResultRepository;

    @Mock
    private ResumeRepository resumeRepository;

    @InjectMocks
    private AnalysisServiceImpl analysisService;

    @Test
    void shouldCreateAnalysisForExistingResume() {
        Long resumeId = 7L;
        Resume resume = Resume.builder().id(resumeId).build();
        AnalysisRequest request = new AnalysisRequest();
        request.setAnalysisType("ATS");

        when(resumeRepository.findById(resumeId)).thenReturn(Optional.of(resume));
        when(analysisResultRepository.save(any(AnalysisResult.class)))
                .thenAnswer(invocation -> {
                    AnalysisResult analysis = invocation.getArgument(0);
                    analysis.setId(11L);
                    return analysis;
                });

        AnalysisResponse response = analysisService.createAnalysis(resumeId, request);

        ArgumentCaptor<AnalysisResult> analysisCaptor =
                ArgumentCaptor.forClass(AnalysisResult.class);
        verify(analysisResultRepository).save(analysisCaptor.capture());
        AnalysisResult persisted = analysisCaptor.getValue();

        assertThat(persisted.getResume()).isSameAs(resume);
        assertThat(persisted.getAnalysisType()).isEqualTo("ATS");
        assertThat(persisted.getStatus()).isEqualTo(AnalysisStatus.PENDING);
        assertThat(response.getId()).isEqualTo(11L);
        assertThat(response.getResumeId()).isEqualTo(resumeId);
        assertThat(response.getAnalysisType()).isEqualTo("ATS");
    }

    @Test
    void shouldRejectAnalysisWhenResumeDoesNotExist() {
        Long resumeId = 404L;
        AnalysisRequest request = new AnalysisRequest();
        request.setAnalysisType("ATS");

        when(resumeRepository.findById(resumeId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> analysisService.createAnalysis(resumeId, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Resume not found with id: " + resumeId);

        verify(analysisResultRepository, never()).save(any(AnalysisResult.class));
    }

    @Test
    void shouldExposePersistenceFailureWhenAnalysisCannotBeSaved() {
        Long resumeId = 7L;
        Resume resume = Resume.builder().id(resumeId).build();
        AnalysisRequest request = new AnalysisRequest();
        request.setAnalysisType("ATS");

        when(resumeRepository.findById(resumeId)).thenReturn(Optional.of(resume));
        when(analysisResultRepository.save(any(AnalysisResult.class)))
                .thenThrow(new DataIntegrityViolationException("database unavailable"));

        assertThatThrownBy(() -> analysisService.createAnalysis(resumeId, request))
                .isInstanceOf(DBException.class)
                .hasMessage("Unable to create analysis for resume: " + resumeId);
    }

    @Test
    void shouldExposePersistenceFailureWhenAnalysesCannotBeFetched() {
        Long resumeId = 7L;

        when(resumeRepository.findById(resumeId))
                .thenReturn(Optional.of(Resume.builder().id(resumeId).build()));
        when(analysisResultRepository.findByResumeId(resumeId))
                .thenThrow(new DataIntegrityViolationException("database unavailable"));

        assertThatThrownBy(() -> analysisService.getAnalysesByResume(resumeId))
                .isInstanceOf(DBException.class)
                .hasMessage("Unable to fetch analyses for resume: " + resumeId);
    }

    @Test
    void shouldExposePersistenceFailureWhenAnalysisCannotBeFetchedById() {
        Long analysisId = 11L;

        when(analysisResultRepository.findById(analysisId))
                .thenThrow(new DataIntegrityViolationException("database unavailable"));

        assertThatThrownBy(() -> analysisService.getAnalysisById(analysisId))
                .isInstanceOf(DBException.class)
                .hasMessage("Unable to fetch analysis with id: " + analysisId);
    }

    @Test
    void shouldAllowProcessingLifecycleTransitions() {
        AnalysisResult analysis = AnalysisResult.builder()
                .id(11L)
                .resume(Resume.builder().id(7L).build())
                .status(AnalysisStatus.PENDING)
                .build();
        when(analysisResultRepository.findById(11L)).thenReturn(Optional.of(analysis));
        when(analysisResultRepository.save(analysis)).thenReturn(analysis);

        AnalysisResponse response =
                analysisService.updateStatus(11L, AnalysisStatus.PROCESSING);

        assertThat(response.getStatus()).isEqualTo(AnalysisStatus.PROCESSING);
        verify(analysisResultRepository).save(analysis);
    }

    @Test
    void shouldRejectInvalidProcessingLifecycleTransition() {
        AnalysisResult analysis = AnalysisResult.builder()
                .id(11L)
                .resume(Resume.builder().id(7L).build())
                .status(AnalysisStatus.PENDING)
                .build();
        when(analysisResultRepository.findById(11L)).thenReturn(Optional.of(analysis));

        assertThatThrownBy(() -> analysisService.updateStatus(11L, AnalysisStatus.COMPLETED))
                .isInstanceOf(InvalidStateException.class);
    }

    @Test
    void shouldPersistScoresAndCompleteProcessingAnalysis() {
        AnalysisResult analysis = AnalysisResult.builder()
                .id(11L)
                .resume(Resume.builder().id(7L).build())
                .status(AnalysisStatus.PROCESSING)
                .build();
        when(analysisResultRepository.findById(11L)).thenReturn(Optional.of(analysis));
        when(analysisResultRepository.save(analysis)).thenReturn(analysis);
        AnalysisResultRequest request = new AnalysisResultRequest();
        request.setAtsScore(82.5);
        request.setGrammarScore(90.0);
        request.setStructureScore(88.0);

        AnalysisResponse response = analysisService.completeAnalysis(11L, request);

        assertThat(response.getStatus()).isEqualTo(AnalysisStatus.COMPLETED);
        assertThat(response.getAtsScore()).isEqualTo(82.5);
        assertThat(analysis.getGrammarScore()).isEqualTo(90.0);
        assertThat(analysis.getStructureScore()).isEqualTo(88.0);
        verify(analysisResultRepository).save(analysis);
    }

    @Test
    void shouldRequireScoresBeforeStatusCanBeSetToCompleted() {
        AnalysisResult analysis = AnalysisResult.builder()
                .id(11L)
                .resume(Resume.builder().id(7L).build())
                .status(AnalysisStatus.PROCESSING)
                .build();
        when(analysisResultRepository.findById(11L)).thenReturn(Optional.of(analysis));

        assertThatThrownBy(() -> analysisService.updateStatus(11L, AnalysisStatus.COMPLETED))
                .isInstanceOf(InvalidStateException.class)
                .hasMessage("Analysis scores are required before completion");
    }
}
