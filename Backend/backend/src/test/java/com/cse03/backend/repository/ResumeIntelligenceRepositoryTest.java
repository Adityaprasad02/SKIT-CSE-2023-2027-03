package com.cse03.backend.repository;

import com.cse03.backend.entity.AnalysisResult;
import com.cse03.backend.entity.Resume;
import com.cse03.backend.entity.User;
import com.cse03.backend.entity.enums.AnalysisStatus;
import com.cse03.backend.entity.enums.LoginAuthProvider;
import com.cse03.backend.entity.enums.ResumeStatus;
import java.time.LocalDateTime;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ResumeIntelligenceRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private AnalysisResultRepository analysisResultRepository;

    @Test
    void shouldPersistExtractedSkillsAndQueryCompletedScoresByResumeOwner() {
        User owner = entityManager.persistAndFlush(User.builder()
                .name("Candidate")
                .username("candidate")
                .email("candidate@example.com")
                .loginAuthProvider(LoginAuthProvider.LOCAL)
                .build());
        Resume resume = resumeRepository.saveAndFlush(Resume.builder()
                .candidateName("Candidate")
                .fileName("resume.pdf")
                .owner(owner)
                .status(ResumeStatus.ANALYZED)
                .extractedSkills(Set.of("Java", "Spring"))
                .build());
        analysisResultRepository.saveAndFlush(AnalysisResult.builder()
                .resume(resume)
                .analysisType("ATS")
                .status(AnalysisStatus.COMPLETED)
                .atsScore(84.0)
                .grammarScore(90.0)
                .structureScore(88.0)
                .createdAt(LocalDateTime.now())
                .build());
        entityManager.clear();

        assertThat(resumeRepository.findById(resume.getId()).orElseThrow().getExtractedSkills())
                .containsExactlyInAnyOrder("Java", "Spring");
        assertThat(analysisResultRepository.findByResume_Owner_IdAndStatus(
                        owner.getId(), AnalysisStatus.COMPLETED))
                .extracting(AnalysisResult::getAtsScore)
                .containsExactly(84.0);
        assertThat(resumeRepository.findOwnedWithSkills(owner.getId()))
                .singleElement()
                .satisfies(ownedResume ->
                        assertThat(ownedResume.getExtractedSkills())
                                .containsExactlyInAnyOrder("Java", "Spring"));
    }
}
