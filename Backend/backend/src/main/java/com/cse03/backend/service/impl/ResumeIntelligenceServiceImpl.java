package com.cse03.backend.service.impl;

import com.cse03.backend.dto.request.JobRequirementsRequest;
import com.cse03.backend.dto.request.ResumeProcessingRequest;
import com.cse03.backend.dto.response.AnalysisResponse;
import com.cse03.backend.dto.response.JobMatchResponse;
import com.cse03.backend.dto.response.ResumeBenchmarkResponse;
import com.cse03.backend.dto.response.ResumeInsightsResponse;
import com.cse03.backend.dto.response.ResumeProcessingResponse;
import com.cse03.backend.dto.response.ResumeResponse;
import com.cse03.backend.dto.response.SkillGapResponse;
import com.cse03.backend.entity.AnalysisResult;
import com.cse03.backend.entity.Resume;
import com.cse03.backend.entity.User;
import com.cse03.backend.entity.enums.AnalysisStatus;
import com.cse03.backend.entity.enums.ResumeStatus;
import com.cse03.backend.exception.InvalidStateException;
import com.cse03.backend.exception.ResourceNotFoundException;
import com.cse03.backend.mapper.AnalysisMapper;
import com.cse03.backend.mapper.ResumeMapper;
import com.cse03.backend.repository.AnalysisResultRepository;
import com.cse03.backend.repository.ResumeRepository;
import com.cse03.backend.service.ResumeIntelligenceService;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class ResumeIntelligenceServiceImpl implements ResumeIntelligenceService {

    private final ResumeRepository resumeRepository;
    private final AnalysisResultRepository analysisResultRepository;

    public ResumeIntelligenceServiceImpl(
            ResumeRepository resumeRepository,
            AnalysisResultRepository analysisResultRepository) {
        this.resumeRepository = resumeRepository;
        this.analysisResultRepository = analysisResultRepository;
    }

    @Override
    @Transactional
    public ResumeResponse startProcessing(Long resumeId) {
        Resume resume = findOwnedResume(resumeId);
        if (resume.getStatus() != ResumeStatus.UPLOADED
                && resume.getStatus() != ResumeStatus.FAILED
                && resume.getStatus() != ResumeStatus.ANALYZED) {
            throw new InvalidStateException("Resume " + resumeId + " cannot be processed from status "
                    + resume.getStatus());
        }
        resume.setStatus(ResumeStatus.PROCESSING);
        return ResumeMapper.toResponse(resumeRepository.save(resume));
    }

    @Override
    @Transactional
    public ResumeProcessingResponse completeProcessing(Long resumeId, ResumeProcessingRequest request) {
        Resume resume = findOwnedResume(resumeId);
        if (resume.getStatus() != ResumeStatus.PROCESSING) {
            throw new InvalidStateException("Resume " + resumeId + " must be processing before results are submitted");
        }
        List<String> skills = normalize(request.getSkills()).values().stream()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        resume.setExtractedSkills(new LinkedHashSet<>(skills));
        resume.setStatus(ResumeStatus.ANALYZED);
        resumeRepository.save(resume);
        return ResumeProcessingResponse.builder()
                .resumeId(resume.getId())
                .status(resume.getStatus())
                .skills(skills)
                .build();
    }

    @Override
    @Transactional
    public ResumeResponse failProcessing(Long resumeId) {
        Resume resume = findOwnedResume(resumeId);
        if (resume.getStatus() != ResumeStatus.PROCESSING) {
            throw new InvalidStateException("Resume " + resumeId + " must be processing before it can fail");
        }
        resume.setStatus(ResumeStatus.FAILED);
        return ResumeMapper.toResponse(resumeRepository.save(resume));
    }

    @Override
    @Transactional
    public ResumeInsightsResponse getInsights(Long resumeId) {
        Resume resume = findOwnedResume(resumeId);
        List<AnalysisResult> analyses = analysisResultRepository.findByResumeId(resumeId);
        AnalysisResponse latestAnalysis = analyses.stream()
                .max(Comparator.comparing(AnalysisResult::getCreatedAt,
                        Comparator.nullsFirst(Comparator.naturalOrder())))
                .map(AnalysisMapper::toResponse)
                .orElse(null);
        return ResumeInsightsResponse.builder()
                .resumeId(resumeId)
                .status(resume.getStatus())
                .skills(sortedSkills(resume))
                .latestAnalysis(latestAnalysis)
                .build();
    }

    @Override
    @Transactional
    public SkillGapResponse getSkillGap(Long resumeId, JobRequirementsRequest request) {
        Resume resume = findOwnedResume(resumeId);
        if (resume.getStatus() != ResumeStatus.ANALYZED
                || resume.getExtractedSkills() == null
                || resume.getExtractedSkills().isEmpty()) {
            throw new InvalidStateException("Resume must be processed before calculating its skill gap");
        }
        Map<String, String> required = normalize(request.getRequiredSkills());
        Set<String> candidateSkills = normalize(resume.getExtractedSkills()).keySet();
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        required.forEach((key, skill) -> (candidateSkills.contains(key) ? matched : missing).add(skill));
        return SkillGapResponse.builder()
                .resumeId(resumeId)
                .matchedSkills(matched)
                .missingSkills(missing)
                .matchPercentage(percentage(matched.size(), required.size()))
                .build();
    }

    @Override
    @Transactional
    public JobMatchResponse findJobMatches(JobRequirementsRequest request) {
        User user = currentUser();
        Map<String, String> required = normalize(request.getRequiredSkills());
        List<JobMatchResponse.ResumeMatch> matches = resumeRepository
                .findOwnedWithSkills(user.getId())
                .stream()
                .filter(resume -> resume.getStatus() == ResumeStatus.ANALYZED)
                .map(resume -> toMatch(resume, required))
                .filter(match -> !match.getMatchedSkills().isEmpty())
                .sorted(Comparator.comparingDouble(JobMatchResponse.ResumeMatch::getMatchPercentage)
                        .reversed()
                        .thenComparing(JobMatchResponse.ResumeMatch::getCandidateName,
                                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .limit(request.getLimit() == null ? 10 : request.getLimit())
                .toList();
        return JobMatchResponse.builder()
                .jobTitle(request.getJobTitle().trim())
                .matches(matches)
                .build();
    }

    @Override
    @Transactional
    public ResumeBenchmarkResponse getBenchmark(Long resumeId) {
        Resume resume = findOwnedResume(resumeId);
        List<AnalysisResult> completed = analysisResultRepository
                .findByResume_Owner_IdAndStatus(currentUser().getId(), AnalysisStatus.COMPLETED)
                .stream()
                .filter(analysis -> analysis.getAtsScore() != null)
                .toList();
        AnalysisResult current = completed.stream()
                .filter(analysis -> analysis.getResume().getId().equals(resumeId))
                .max(Comparator.comparing(AnalysisResult::getCreatedAt,
                        Comparator.nullsFirst(Comparator.naturalOrder())))
                .orElseThrow(() -> new InvalidStateException(
                        "No completed ATS analysis is available for resume: " + resumeId));

        Map<Long, AnalysisResult> latestByResume = new LinkedHashMap<>();
        completed.stream()
                .filter(analysis -> !analysis.getResume().getId().equals(resumeId))
                .sorted(Comparator.comparing(AnalysisResult::getCreatedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(analysis -> latestByResume.put(analysis.getResume().getId(), analysis));
        if (latestByResume.isEmpty()) {
            throw new InvalidStateException("At least one other analyzed resume is required for benchmarking");
        }
        double average = latestByResume.values().stream()
                .mapToDouble(AnalysisResult::getAtsScore)
                .average()
                .orElseThrow();
        return ResumeBenchmarkResponse.builder()
                .resumeId(resumeId)
                .atsScore(current.getAtsScore())
                .ownerAverageAtsScore(round(average))
                .differenceFromAverage(round(current.getAtsScore() - average))
                .baselineSampleSize(latestByResume.size())
                .build();
    }

    private JobMatchResponse.ResumeMatch toMatch(Resume resume, Map<String, String> required) {
        Set<String> candidateSkills = normalize(resume.getExtractedSkills()).keySet();
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        required.forEach((key, skill) -> (candidateSkills.contains(key) ? matched : missing).add(skill));
        return JobMatchResponse.ResumeMatch.builder()
                .resumeId(resume.getId())
                .candidateName(resume.getCandidateName())
                .matchPercentage(percentage(matched.size(), required.size()))
                .matchedSkills(matched)
                .missingSkills(missing)
                .build();
    }

    private Resume findOwnedResume(Long resumeId) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + resumeId));
        if (!currentUser().getId().equals(resume.getOwner() == null ? null : resume.getOwner().getId())) {
            throw new ResourceNotFoundException("Resume not found with id: " + resumeId);
        }
        return resume;
    }

    private User currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof User user)) {
            throw new AccessDeniedException("Authenticated user is required");
        }
        return user;
    }

    private List<String> sortedSkills(Resume resume) {
        return resume.getExtractedSkills() == null
                ? List.of()
                : resume.getExtractedSkills().stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private Map<String, String> normalize(Collection<String> values) {
        Map<String, String> normalized = new LinkedHashMap<>();
        values.forEach(value -> normalized.putIfAbsent(value.trim().toLowerCase(Locale.ROOT), value.trim()));
        return normalized;
    }

    private double percentage(int matched, int total) {
        return round(matched * 100.0 / total);
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
