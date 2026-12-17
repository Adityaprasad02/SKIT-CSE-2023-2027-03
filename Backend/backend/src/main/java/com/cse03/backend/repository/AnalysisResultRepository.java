package com.cse03.backend.repository;

import com.cse03.backend.entity.AnalysisResult;
import com.cse03.backend.entity.enums.AnalysisStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AnalysisResultRepository
        extends JpaRepository<AnalysisResult, Long> {

    List<AnalysisResult> findByResumeId(Long resumeId);

    List<AnalysisResult> findByResume_Owner_IdAndStatus(UUID ownerId, AnalysisStatus status);

    void deleteByResumeId(Long resumeId);
}


/*
mapper
├── ResumeMapper.java
└── AnalysisMapper.java
 */