package com.trustage.job.repository;

import com.trustage.job.entity.JobRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Set;

@Repository
public interface JobRequestRepository extends JpaRepository<JobRequest, Long> {
    List<JobRequest> findAllByClientIdOrderByCreatedAtDesc(Long clientId);

    List<JobRequest> findAllByCompanyIdOrderByInspectionAtDesc(Long companyId);

    List<JobRequest> findAllByWorkerIdOrderByInspectionAtDesc(Long workerId);

    @Query("""
            select request.workerId from JobRequest request
            where request.jobRequestStatus in (JobRequestStatus.OPEN, JobRequestStatus.ACCEPTED)
              and request.inspectionAt > :after
              and request.inspectionAt < :before
            """)
    Set<Long> findBusyWorkerIds(Instant after, Instant before);
}
