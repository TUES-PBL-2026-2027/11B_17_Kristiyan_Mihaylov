package com.trustage.job.repository;

import com.trustage.job.entity.JobUpdatePhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface JobUpdatePhotoRepository extends JpaRepository<JobUpdatePhoto, Long> {
    Optional<JobUpdatePhoto> findByIdAndJobUpdateJobId(Long id, Long jobId);
}
