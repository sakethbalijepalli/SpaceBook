package com.spacebook.repository;

import com.spacebook.domain.AvailabilityWindow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AvailabilityWindowRepository extends JpaRepository<AvailabilityWindow, UUID> {

    List<AvailabilityWindow> findBySpaceId(UUID spaceId);

    Optional<AvailabilityWindow> findBySpaceIdAndDayOfWeek(UUID spaceId, DayOfWeek dayOfWeek);

    void deleteBySpaceId(UUID spaceId);
}
