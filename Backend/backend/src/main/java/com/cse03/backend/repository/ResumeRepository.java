package com.cse03.backend.repository;

import com.cse03.backend.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ResumeRepository
        extends JpaRepository<Resume, Long> {

    Page<Resume> findByOwnerId(UUID ownerId, Pageable pageable);

    @Query("select distinct r from Resume r left join fetch r.extractedSkills "
            + "where r.owner.id = :ownerId order by r.uploadedAt desc")
    List<Resume> findOwnedWithSkills(@Param("ownerId") UUID ownerId);
}
