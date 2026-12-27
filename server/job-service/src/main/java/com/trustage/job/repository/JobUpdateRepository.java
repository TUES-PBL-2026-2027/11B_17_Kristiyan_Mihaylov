package com.trustage.job.repository;

import com.trustage.job.entity.JobUpdate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JobUpdateRepository extends JpaRepository<JobUpdate, Long> {
    List<JobUpdate> findAllByJobIdOrderByCreatedAtDesc(Long jobId);

    @Query("""
            select count(update) from JobUpdate update
            where update.job.companyId = :companyId
              and update.late = :late
              and update.createdAt >= update.job.startedAt
            """)
    long countAfterStart(Long companyId, boolean late);
}
