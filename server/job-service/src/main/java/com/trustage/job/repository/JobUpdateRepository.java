package com.trustage.job.repository;

import com.trustage.job.entity.JobUpdate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JobUpdateRepository extends JpaRepository<JobUpdate, Long> {
    List<JobUpdate> findAllByJobIdOrderByCreatedAtDesc(Long jobId);
}
