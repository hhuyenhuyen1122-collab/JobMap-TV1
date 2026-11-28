package com.jobmap.server.repo;

import com.jobmap.server.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    Optional<Review> findByApplicantIdAndOwnerId(long applicantId, String ownerId);

    List<Review> findByApplicantIdOrderByCreatedAtDesc(long applicantId);

    List<Review> findByOwnerIdOrderByCreatedAtDesc(String ownerId);

    void deleteByApplicantId(long applicantId);
}
