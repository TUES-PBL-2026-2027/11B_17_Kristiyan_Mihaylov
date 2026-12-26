package com.trustage.job.repository;

import com.trustage.job.entity.JobAssignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JobAssignmentRepository extends JpaRepository<JobAssignment, Long> {
    boolean existsByJobIdAndWorkerId(Long jobId, Long workerId);

    Optional<JobAssignment> findByJobIdAndWorkerId(Long jobId, Long workerId);

    List<JobAssignment> findAllByJobId(Long jobId);

    @EntityGraph(attributePaths = "job.offer.jobRequest")
    List<JobAssignment> findAllByWorkerId(Long workerId);
}
