package com.spacebook.repository;

import com.spacebook.domain.City;
import com.spacebook.domain.Space;
import com.spacebook.domain.SpaceCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Data access for {@link Space} entities, including filtered search and locked lookups.
 */
@Repository
public interface SpaceRepository extends JpaRepository<Space, UUID> {

    /** Returns a page of active spaces. */
    Page<Space> findByActiveTrue(Pageable pageable);

    /** Returns a page of active spaces awaiting admin approval, for the admin review queue. */
    Page<Space> findByActiveTrueAndApprovedFalse(Pageable pageable);

    /** Returns a page of active spaces in the given city. */
    Page<Space> findByCityAndActiveTrue(City city, Pageable pageable);

    /** Returns a page of active spaces in the given category. */
    Page<Space> findByCategoryAndActiveTrue(SpaceCategory category, Pageable pageable);

    /** Returns a page of active spaces matching both city and category. */
    Page<Space> findByCityAndCategoryAndActiveTrue(City city, SpaceCategory category, Pageable pageable);

    /** Returns the active spaces owned by the given host. */
    List<Space> findByHostIdAndActiveTrue(UUID hostId);

    /** Returns all spaces owned by the given host, including inactive ones. */
    List<Space> findByHostId(UUID hostId);

    /**
     * Searches active spaces, applying each supplied filter only when it is non-null.
     *
     * @return a page of matching spaces
     */
    @Query("SELECT s FROM Space s WHERE s.active = true AND s.approved = true " +
           "AND (:city IS NULL OR s.city = :city) " +
           "AND (:category IS NULL OR s.category = :category) " +
           "AND (:minPrice IS NULL OR s.pricePerHour >= :minPrice) " +
           "AND (:maxPrice IS NULL OR s.pricePerHour <= :maxPrice) " +
           "AND (:minCapacity IS NULL OR s.maxCapacity >= :minCapacity)")
    Page<Space> search(
        @Param("city") City city,
        @Param("category") SpaceCategory category,
        @Param("minPrice") Integer minPrice,
        @Param("maxPrice") Integer maxPrice,
        @Param("minCapacity") Integer minCapacity,
        Pageable pageable
    );
    /**
     * Finds a space by id while acquiring a pessimistic write lock, used to serialise booking creation.
     *
     * @param id the space identifier
     * @return the matching space, if present
     */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Space s WHERE s.id = :id")
    Optional<Space> findByIdForUpdate(@Param("id") UUID id);
}
