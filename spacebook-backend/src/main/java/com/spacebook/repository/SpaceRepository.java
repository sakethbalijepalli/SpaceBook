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

@Repository
public interface SpaceRepository extends JpaRepository<Space, UUID> {

    Page<Space> findByActiveTrue(Pageable pageable);

    Page<Space> findByCityAndActiveTrue(City city, Pageable pageable);

    Page<Space> findByCategoryAndActiveTrue(SpaceCategory category, Pageable pageable);

    Page<Space> findByCityAndCategoryAndActiveTrue(City city, SpaceCategory category, Pageable pageable);

    List<Space> findByHostIdAndActiveTrue(UUID hostId);

    List<Space> findByHostId(UUID hostId);

    @Query("SELECT s FROM Space s WHERE s.active = true " +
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
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Space s WHERE s.id = :id")
    Optional<Space> findByIdForUpdate(@Param("id") UUID id);
}
