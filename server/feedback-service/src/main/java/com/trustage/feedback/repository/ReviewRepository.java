package com.trustage.feedback.repository;

import com.trustage.feedback.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    boolean existsByJobId(Long jobId);
    List<Review> findAllByClientIdOrderByCreatedAtDesc(Long clientId);
    List<Review> findAllByCompanyIdOrderByCreatedAtDesc(Long companyId);
    long countByCompanyId(Long companyId);

    @Query("select avg(review.rating) from Review review where review.companyId = :companyId")
    Optional<Double> findAverageRating(Long companyId);
}
