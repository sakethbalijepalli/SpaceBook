package com.spacebook.service;

import com.spacebook.domain.*;
import com.spacebook.dto.*;
import com.spacebook.repository.AvailabilityWindowRepository;
import com.spacebook.repository.BookingRepository;
import com.spacebook.repository.SpaceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Application service for searching, creating, updating, and converting space listings, and for
 * computing per-day availability slots.
 */
@Service
public class SpaceService {

    private final SpaceRepository spaceRepository;
    private final AvailabilityWindowRepository availabilityWindowRepository;
    private final BookingRepository bookingRepository;

    /**
     * Creates a space service with its space, availability, and booking repositories.
     */
    public SpaceService(SpaceRepository spaceRepository,
                        AvailabilityWindowRepository availabilityWindowRepository,
                        BookingRepository bookingRepository) {
        this.spaceRepository = spaceRepository;
        this.availabilityWindowRepository = availabilityWindowRepository;
        this.bookingRepository = bookingRepository;
    }

    /**
     * Searches active spaces by the given filters and sort order.
     *
     * @param sort the sort key (e.g. {@code price_asc}, {@code price_desc}, {@code rating}, {@code newest})
     * @return a paginated response of matching spaces
     */
    @Transactional(readOnly = true)
    public PaginatedResponse<SpaceDto> search(
            City city, SpaceCategory category, Integer minGuests, Integer minPrice,
            Integer maxPrice, String sort, int page, int size
    ) {
        Sort sorting = Sort.unsorted();
        if (sort != null) {
            switch (sort) {
                case "price_asc":
                    sorting = Sort.by("pricePerHour").ascending();
                    break;
                case "price_desc":
                    sorting = Sort.by("pricePerHour").descending();
                    break;
                case "rating":
                    sorting = Sort.by("averageRating").descending();
                    break;
                case "newest":
                    sorting = Sort.by("createdAt").descending();
                    break;
            }
        }
        Pageable pageable = PageRequest.of(page, size, sorting);

        Page<Space> spacePage = spaceRepository.search(
                city, category, minPrice, maxPrice, minGuests, pageable
        );

        List<SpaceDto> dtos = spacePage.getContent().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());

        String nextCursor = spacePage.hasNext() ? String.valueOf(page + 1) : null;

        return PaginatedResponse.<SpaceDto>builder()
                .items(dtos)
                .cursor(nextCursor)
                .hasMore(spacePage.hasNext())
                .build();
    }

    /**
     * Retrieves a space by its identifier without applying the approval visibility gate.
     *
     * @param id the space identifier
     * @return the space details
     * @throws IllegalArgumentException if no space matches the identifier
     */
    @Transactional(readOnly = true)
    public SpaceDto getById(UUID id) {
        Space space = spaceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Space not found with id: " + id));
        return convertToDto(space);
    }

    /**
     * Retrieves a space by its identifier, applying the approval visibility gate.
     *
     * <p>A pending (unapproved) listing must not be exposed to the public: it is only visible to its
     * owning host and to admins for preview. Any other viewer is treated as if the listing does not
     * exist, so the controller returns a 404 rather than leaking the existence of unapproved content.
     *
     * @param id       the space identifier
     * @param viewerId the id of the authenticated viewer, or {@code null} for an anonymous request
     * @param isAdmin  whether the viewer is an admin
     * @return the space details
     * @throws IllegalArgumentException if no space matches the identifier or the viewer may not see it
     */
    @Transactional(readOnly = true)
    public SpaceDto getVisibleById(UUID id, UUID viewerId, boolean isAdmin) {
        Space space = spaceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Space not found with id: " + id));

        if (!space.isApproved()) {
            boolean isOwner = viewerId != null
                    && space.getHost() != null
                    && space.getHost().getId().equals(viewerId);
            if (!isOwner && !isAdmin) {
                // Treat as not found — do not disclose that a pending listing exists.
                throw new IllegalArgumentException("Space not found with id: " + id);
            }
        }

        return convertToDto(space);
    }

    /**
     * Computes hourly availability slots for a space on a date, marking slots that overlap active
     * bookings as unavailable.
     *
     * @param spaceId the space identifier
     * @param date    the date to compute availability for
     * @return the ordered hourly slots, or an empty list if the space is closed that day
     * @throws IllegalArgumentException if no space matches the identifier
     */
    @Transactional(readOnly = true)
    public List<TimeSlot> getAvailability(UUID spaceId, LocalDate date) {
        Space space = spaceRepository.findById(spaceId)
                .orElseThrow(() -> new IllegalArgumentException("Space not found with id: " + spaceId));

        DayOfWeek dayOfWeek = date.getDayOfWeek();
        Optional<AvailabilityWindow> windowOpt = availabilityWindowRepository.findBySpaceIdAndDayOfWeek(spaceId, dayOfWeek);

        List<TimeSlot> slots = new ArrayList<>();
        if (windowOpt.isEmpty()) {
            // Space closed on this day of week
            return slots;
        }

        AvailabilityWindow window = windowOpt.get();
        LocalTime openTime = window.getOpenTime();
        LocalTime closeTime = window.getCloseTime();

        // Fetch bookings for this space on the given date
        List<BookingStatus> activeStatuses = List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.COMPLETED);
        List<Booking> bookings = bookingRepository.findBySpaceIdAndBookingDateAndStatusIn(spaceId, date, activeStatuses);

        // Generate hourly slots
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
        LocalTime current = openTime;
        while (current.plusHours(1).isBefore(closeTime) || current.plusHours(1).equals(closeTime)) {
            LocalTime slotStart = current;
            LocalTime slotEnd = current.plusHours(1);

            // Check if slot overlaps with any active booking
            boolean isAvailable = true;
            for (Booking booking : bookings) {
                LocalTime bookingStart = booking.getStartTime();
                LocalTime bookingEnd = booking.getEndTime();

                // Overlap if: slotStart < bookingEnd AND slotEnd > bookingStart
                if (slotStart.isBefore(bookingEnd) && slotEnd.isAfter(bookingStart)) {
                    isAvailable = false;
                    break;
                }
            }

            slots.add(new TimeSlot(slotStart.format(timeFormatter), slotEnd.format(timeFormatter), isAvailable));
            current = slotEnd;
        }

        return slots;
    }

    /**
     * Creates a new active space for the given host, persisting its availability windows.
     *
     * @param dto  the space details to create
     * @param host the owning host
     * @return the created space
     */
    @Transactional
    public SpaceDto createSpace(SpaceDto dto, User host) {
        Space space = new Space();
        updateSpaceEntity(space, dto);
        space.setHost(host);
        space.setActive(true);

        Space savedSpace = spaceRepository.save(space);

        // Save availability windows
        if (dto.getAvailabilityWindows() != null) {
            for (SpaceDto.AvailabilityWindowDto wDto : dto.getAvailabilityWindows()) {
                AvailabilityWindow window = AvailabilityWindow.builder()
                        .space(savedSpace)
                        .dayOfWeek(toBackendDayOfWeek(wDto.getDayOfWeek()))
                        .openTime(LocalTime.parse(wDto.getOpenTime()))
                        .closeTime(LocalTime.parse(wDto.getCloseTime()))
                        .build();
                availabilityWindowRepository.save(window);
            }
        }

        return convertToDto(savedSpace);
    }

    /**
     * Updates a space listing and replaces its availability windows.
     *
     * @param id   the space identifier
     * @param dto  the updated space details
     * @param host the user performing the update
     * @return the updated space
     */
    @Transactional
    public SpaceDto updateSpace(UUID id, SpaceDto dto, User host) {
        Space space = spaceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Space not found"));

        if (!space.getHost().getId().equals(host.getId()) && host.getRole() != UserRole.ADMIN) {
            throw new IllegalStateException("Only host or admin can update listing");
        }

        updateSpaceEntity(space, dto);
        Space savedSpace = spaceRepository.save(space);

        // Replace availability windows
        if (dto.getAvailabilityWindows() != null) {
            availabilityWindowRepository.deleteBySpaceId(id);
            for (SpaceDto.AvailabilityWindowDto wDto : dto.getAvailabilityWindows()) {
                AvailabilityWindow window = AvailabilityWindow.builder()
                        .space(savedSpace)
                        .dayOfWeek(toBackendDayOfWeek(wDto.getDayOfWeek()))
                        .openTime(LocalTime.parse(wDto.getOpenTime()))
                        .closeTime(LocalTime.parse(wDto.getCloseTime()))
                        .build();
                availabilityWindowRepository.save(window);
            }
        }

        return convertToDto(savedSpace);
    }

    /**
     * Retrieves all spaces for a host, including inactive listings.
     *
     * @param host the host whose spaces to return
     * @return a paginated response containing all of the host's spaces
     */
    @Transactional(readOnly = true)
    public PaginatedResponse<SpaceDto> getHostSpaces(User host) {
        List<SpaceDto> dtos = spaceRepository.findByHostId(host.getId())
                .stream().map(this::convertToDto).collect(Collectors.toList());
        return PaginatedResponse.<SpaceDto>builder()
                .items(dtos).cursor(null).hasMore(false).build();
    }

    /**
     * Marks a space as inactive.
     *
     * @param id   the space identifier
     * @param host the user requesting the deletion
     */
    @Transactional
    public void deleteSpace(UUID id, User host) {
        Space space = spaceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Space not found"));

        if (!space.getHost().getId().equals(host.getId()) && host.getRole() != UserRole.ADMIN) {
            throw new IllegalStateException("Only host or admin can delete listing");
        }

        // Soft delete
        space.setActive(false);
        spaceRepository.save(space);
    }

    private void updateSpaceEntity(Space space, SpaceDto dto) {
        space.setTitle(dto.getTitle());
        space.setDescription(dto.getDescription());
        space.setCategory(dto.getCategory());
        space.setCity(dto.getCity());
        space.setAddress(dto.getAddress());
        space.setLatitude(dto.getLatitude());
        space.setLongitude(dto.getLongitude());
        space.setPricePerHour(dto.getPricePerHour());
        space.setMinHours(dto.getMinHours() > 0 ? dto.getMinHours() : 1);
        space.setMaxCapacity(dto.getMaxCapacity());
        space.setRules(dto.getRules());

        if (dto.getPhotos() != null) {
            List<String> urls = dto.getPhotos().stream()
                    .map(SpaceDto.SpacePhotoDto::getUrl)
                    .collect(Collectors.toList());
            space.setPhotoUrls(urls);

            // Determine cover photo
            String cover = dto.getCoverPhotoUrl();
            if (cover == null && !urls.isEmpty()) {
                cover = urls.get(0);
            }
            space.setCoverPhotoUrl(cover);
        }
        space.setAmenities(dto.getAmenities());
    }

    /**
     * Converts a space entity into its API DTO, including host, photos, and availability windows.
     *
     * @param space the space to convert
     * @return the populated space DTO
     */
    public SpaceDto convertToDto(Space space) {
        UserDto hostDto = null;
        if (space.getHost() != null) {
            hostDto = UserDto.builder()
                    .id(space.getHost().getId())
                    .phone(space.getHost().getPhone())
                    .fullName(space.getHost().getFullName())
                    .email(space.getHost().getEmail())
                    .role(space.getHost().getRole())
                    .verified(space.getHost().isVerified())
                    .avatarUrl(space.getHost().getAvatarUrl())
                    .build();
        }

        List<SpaceDto.SpacePhotoDto> photos = new ArrayList<>();
        if (space.getPhotoUrls() != null) {
            for (int i = 0; i < space.getPhotoUrls().size(); i++) {
                String url = space.getPhotoUrls().get(i);
                photos.add(SpaceDto.SpacePhotoDto.builder()
                        .id(space.getId() + "_" + i)
                        .spaceId(space.getId().toString())
                        .url(url)
                        .isCover(url.equals(space.getCoverPhotoUrl()))
                        .sortOrder(i)
                        .build());
            }
        }

        List<AvailabilityWindow> windows = availabilityWindowRepository.findBySpaceId(space.getId());
        List<SpaceDto.AvailabilityWindowDto> windowDtos = windows.stream()
                .map(w -> SpaceDto.AvailabilityWindowDto.builder()
                        .id(w.getId())
                        .spaceId(space.getId())
                        .dayOfWeek(toFrontendDayOfWeek(w.getDayOfWeek()))
                        .openTime(w.getOpenTime().toString())
                        .closeTime(w.getCloseTime().toString())
                        .build())
                .collect(Collectors.toList());

        return SpaceDto.builder()
                .id(space.getId())
                .title(space.getTitle())
                .description(space.getDescription())
                .category(space.getCategory())
                .city(space.getCity())
                .address(space.getAddress())
                .latitude(space.getLatitude())
                .longitude(space.getLongitude())
                .pricePerHour(space.getPricePerHour())
                .minHours(space.getMinHours())
                .maxCapacity(space.getMaxCapacity())
                .coverPhotoUrl(space.getCoverPhotoUrl())
                .photos(photos)
                .availabilityWindows(windowDtos)
                .amenities(space.getAmenities() != null ? new ArrayList<>(space.getAmenities()) : null)
                .rules(space.getRules())
                .active(space.isActive())
                .approved(space.isApproved())
                .averageRating(space.getAverageRating())
                .reviewCount(space.getReviewCount())
                .host(hostDto)
                .build();
    }

    private int toFrontendDayOfWeek(DayOfWeek day) {
        if (day == DayOfWeek.SUNDAY) return 0;
        return day.getValue();
    }

    private DayOfWeek toBackendDayOfWeek(int day) {
        if (day == 0) return DayOfWeek.SUNDAY;
        return DayOfWeek.of(day);
    }
}
