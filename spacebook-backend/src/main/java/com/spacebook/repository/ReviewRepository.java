package com.spacebook.repository;

import com.spacebook.domain.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ReviewRepository extends JpaRepository<Review, UUID> {

    Page<Review> findBySpaceIdOrderByCreatedAtDesc(UUID spaceId, Pageable pageable);

    boolean existsByBookingId(UUID bookingId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.space.id = :spaceId")
    Double averageRatingBySpaceId(@Param("spaceId") UUID spaceId);

    long countBySpaceId(UUID spaceId);
}
