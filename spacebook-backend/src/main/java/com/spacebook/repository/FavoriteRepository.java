package com.spacebook.repository;

import com.spacebook.domain.Favorite;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Data access for {@link Favorite} entities.
 */
@Repository
public interface FavoriteRepository extends JpaRepository<Favorite, UUID> {

    boolean existsByUserIdAndSpaceId(UUID userId, UUID spaceId);

    Page<Favorite> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    @Query("select f.space.id from Favorite f where f.user.id = :userId")
    List<UUID> findSpaceIdsByUserId(@Param("userId") UUID userId);

    void deleteByUserIdAndSpaceId(UUID userId, UUID spaceId);
}
