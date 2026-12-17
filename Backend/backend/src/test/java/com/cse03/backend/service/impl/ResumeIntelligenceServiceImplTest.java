package com.cse03.backend.service.impl;

import com.cse03.backend.dto.request.JobRequirementsRequest;
import com.cse03.backend.dto.request.ResumeProcessingRequest;
import com.cse03.backend.dto.response.JobMatchResponse;
import com.cse03.backend.dto.response.ResumeBenchmarkResponse;
import com.cse03.backend.dto.response.SkillGapResponse;
import com.cse03.backend.entity.AnalysisResult;
import com.cse03.backend.entity.Resume;
import com.cse03.backend.entity.User;
import com.cse03.backend.entity.enums.AnalysisStatus;
import com.cse03.backend.entity.enums.ResumeStatus;
import com.cse03.backend.exception.InvalidStateException;
import com.cse03.backend.exception.ResourceNotFoundException;
import com.cse03.backend.repository.AnalysisResultRepository;
import com.cse03.backend.repository.ResumeRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResumeIntelligenceServiceImplTest {

    @Mock
    private ResumeRepository resumeRepository;

    @Mock
    private AnalysisResultRepository analysisResultRepository;

    @InjectMocks
    private ResumeIntelligenceServiceImpl service;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder().id(UUID.randomUUID()).name("Candidate").build();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                user, null, user.getAuthorities()));
        SecurityContextHolder.setContext(context);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldPersistNormalizedSkillsWhenProcessingCompletes() {
        Resume resume = ownedResume(7L, ResumeStatus.PROCESSING);
        when(resumeRepository.findById(7L)).thenReturn(Optional.of(resume));
        ResumeProcessingRequest request = new ResumeProcessingRequest();
        request.setSkills(List.of(" Java ", "java", "Spring"));

        var response = service.completeProcessing(7L, request);

        assertThat(resume.getStatus()).isEqualTo(ResumeStatus.ANALYZED);
        assertThat(resume.getExtractedSkills()).containsExactlyInAnyOrder("Java", "Spring");
        assertThat(response.getSkills()).containsExactly("Java", "Spring");
        verify(resumeRepository).save(resume);
    }

    @Test
    void shouldRejectProcessingResultsWhenResumeIsNotProcessing() {
        when(resumeRepository.findById(7L))
                .thenReturn(Optional.of(ownedResume(7L, ResumeStatus.UPLOADED)));
        ResumeProcessingRequest request = new ResumeProcessingRequest();
        request.setSkills(List.of("Java"));

        assertThatThrownBy(() -> service.completeProcessing(7L, request))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("must be processing");
    }

    @Test
    void shouldHideAnotherUsersResume() {
        Resume resume = Resume.builder()
                .id(7L)
                .owner(User.builder().id(UUID.randomUUID()).build())
                .status(ResumeStatus.ANALYZED)
                .build();
        when(resumeRepository.findById(7L)).thenReturn(Optional.of(resume));

        assertThatThrownBy(() -> service.getInsights(7L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Resume not found with id: 7");
    }

    @Test
    void shouldCalculateSkillGapWithoutCaseSensitivity() {
        Resume resume = ownedResume(7L, ResumeStatus.ANALYZED);
        resume.setExtractedSkills(Set.of("Java", "Spring"));
        when(resumeRepository.findById(7L)).thenReturn(Optional.of(resume));
        JobRequirementsRequest request = jobRequirements("Backend Engineer", List.of("java", "SQL"));

        SkillGapResponse response = service.getSkillGap(7L, request);

        assertThat(response.getMatchedSkills()).containsExactly("java");
        assertThat(response.getMissingSkills()).containsExactly("SQL");
        assertThat(response.getMatchPercentage()).isEqualTo(50.0);
    }

    @Test
    void shouldRankOnlyMatchingOwnedResumes() {
        Resume best = ownedResume(7L, ResumeStatus.ANALYZED);
        best.setCandidateName("Best Match");
        best.setExtractedSkills(Set.of("Java", "SQL"));
        Resume partial = ownedResume(8L, ResumeStatus.ANALYZED);
        partial.setCandidateName("Partial Match");
        partial.setExtractedSkills(Set.of("Java"));
        Resume unprocessed = ownedResume(9L, ResumeStatus.UPLOADED);
        unprocessed.setExtractedSkills(Set.of("Java", "SQL"));
        when(resumeRepository.findOwnedWithSkills(user.getId()))
                .thenReturn(List.of(partial, unprocessed, best));

        JobMatchResponse response = service.findJobMatches(
                jobRequirements("Backend Engineer", List.of("Java", "SQL")));

        assertThat(response.getMatches())
                .extracting(JobMatchResponse.ResumeMatch::getResumeId)
                .containsExactly(7L, 8L);
        assertThat(response.getMatches().get(0).getMatchPercentage()).isEqualTo(100.0);
        assertThat(response.getMatches().get(1).getMatchPercentage()).isEqualTo(50.0);
    }

    @Test
    void shouldBenchmarkAgainstLatestCompletedScorePerOtherResume() {
        Resume targetResume = ownedResume(7L, ResumeStatus.ANALYZED);
        when(resumeRepository.findById(7L)).thenReturn(Optional.of(targetResume));
        AnalysisResult target = analysis(1L, targetResume, 90.0, LocalDateTime.of(2026, 1, 3, 0, 0));
        Resume peer = ownedResume(8L, ResumeStatus.ANALYZED);
        AnalysisResult olderPeer = analysis(2L, peer, 40.0, LocalDateTime.of(2026, 1, 1, 0, 0));
        AnalysisResult latestPeer = analysis(3L, peer, 80.0, LocalDateTime.of(2026, 1, 2, 0, 0));
        Resume secondPeer = ownedResume(9L, ResumeStatus.ANALYZED);
        AnalysisResult secondPeerAnalysis =
                analysis(4L, secondPeer, 60.0, LocalDateTime.of(2026, 1, 2, 0, 0));
        when(analysisResultRepository.findByResume_Owner_IdAndStatus(
                user.getId(), AnalysisStatus.COMPLETED))
                .thenReturn(List.of(target, olderPeer, latestPeer, secondPeerAnalysis));

        ResumeBenchmarkResponse response = service.getBenchmark(7L);

        assertThat(response.getAtsScore()).isEqualTo(90.0);
        assertThat(response.getOwnerAverageAtsScore()).isEqualTo(70.0);
        assertThat(response.getDifferenceFromAverage()).isEqualTo(20.0);
        assertThat(response.getBaselineSampleSize()).isEqualTo(2);
    }

    private Resume ownedResume(Long id, ResumeStatus status) {
        return Resume.builder()
                .id(id)
                .candidateName("Candidate " + id)
                .fileName("resume-" + id + ".pdf")
                .owner(user)
                .status(status)
                .build();
    }

    private JobRequirementsRequest jobRequirements(String title, List<String> skills) {
        JobRequirementsRequest request = new JobRequirementsRequest();
        request.setJobTitle(title);
        request.setRequiredSkills(skills);
        return request;
    }

    private AnalysisResult analysis(Long id, Resume resume, double score, LocalDateTime createdAt) {
        return AnalysisResult.builder()
                .id(id)
                .resume(resume)
                .status(AnalysisStatus.COMPLETED)
                .atsScore(score)
                .grammarScore(score)
                .structureScore(score)
                .createdAt(createdAt)
                .build();
    }
}
