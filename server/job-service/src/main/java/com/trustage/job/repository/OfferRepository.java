package com.trustage.job.repository;

import com.trustage.job.entity.Offer;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OfferRepository extends JpaRepository<Offer, Long> {
    boolean existsByJobRequestId(Long jobRequestId);

    List<Offer> findAllByJobRequestId(Long jobRequestId);

    @EntityGraph(attributePaths = "jobRequest")
    List<Offer> findAllByCompanyId(Long companyId);
}
