package com.trustage.job.repository;

import com.trustage.job.entity.Job;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface JobRepository extends JpaRepository<Job, Long> {
    @EntityGraph(attributePaths = "offer.jobRequest")
    List<Job> findAllByClientId(Long clientId);

    @EntityGraph(attributePaths = "offer.jobRequest")
    List<Job> findAllByCompanyId(Long companyId);

    @Query("""
            select count(job) from Job job
            where job.companyId = :companyId
              and ((job.jobStatus = JobStatus.IN_PROGRESS and job.nextUpdateDue < :now)
                or (job.jobStatus = JobStatus.COMPLETED and job.nextUpdateDue < job.completedAt))
            """)
    long countMissedUpdates(Long companyId, Instant now);
}
