package com.trustage.job.repository;

import com.trustage.job.entity.Job;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JobRepository extends JpaRepository<Job, Long> {
    @EntityGraph(attributePaths = "offer.jobRequest")
    List<Job> findAllByClientId(Long clientId);

    @EntityGraph(attributePaths = "offer.jobRequest")
    List<Job> findAllByCompanyId(Long companyId);
}
