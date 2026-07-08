package com.spacebook.service;

import com.spacebook.domain.*;
import com.spacebook.dto.*;
import com.spacebook.repository.AvailabilityWindowRepository;
import com.spacebook.repository.BookingRepository;
import com.spacebook.repository.SpaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SpaceServiceTest {

    @Mock
    private SpaceRepository spaceRepository;

    @Mock
    private AvailabilityWindowRepository availabilityWindowRepository;

    @Mock
    private BookingRepository bookingRepository;

    @InjectMocks
    private SpaceService spaceService;

    private User host;
    private Space space;
    private UUID spaceId;
    private AvailabilityWindow mondayWindow;

    @BeforeEach
    void setUp() {
        host = User.builder()
                .id(UUID.randomUUID())
                .phone("+919999999999")
                .fullName("Aditya Sharma")
                .role(UserRole.HOST)
                .verified(true)
                .build();

        spaceId = UUID.randomUUID();
        space = Space.builder()
                .id(spaceId)
                .host(host)
                .title("Creative Studio")
                .description("A cool creative space")
                .category(SpaceCategory.DANCE_STUDIO)
                .city(City.BANGALORE)
                .address("Indiranagar, Bangalore")
                .pricePerHour(150000)
                .minHours(1)
                .maxCapacity(15)
                .photoUrls(Arrays.asList("http://photo1.jpg"))
                .coverPhotoUrl("http://photo1.jpg")
                .active(true)
                .build();

        mondayWindow = AvailabilityWindow.builder()
                .id(UUID.randomUUID())
                .space(space)
                .dayOfWeek(DayOfWeek.MONDAY)
                .openTime(LocalTime.of(9, 0))
                .closeTime(LocalTime.of(12, 0)) // 3 slots: 9-10, 10-11, 11-12
                .build();
    }

    @Test
    void search_shouldReturnPaginatedResponse() {
        Page<Space> page = new PageImpl<>(Collections.singletonList(space));
        when(spaceRepository.search(any(), any(), any(), any(), any(), any(Pageable.class))).thenReturn(page);

        PaginatedResponse<SpaceDto> response = spaceService.search(
                City.BANGALORE, SpaceCategory.DANCE_STUDIO, null, null, null, "price_asc", 0, 10
        );

        assertNotNull(response);
        assertEquals(1, response.getItems().size());
        assertEquals("Creative Studio", response.getItems().get(0).getTitle());
    }

    @Test
    void getById_validId_shouldReturnSpace() {
        when(spaceRepository.findById(spaceId)).thenReturn(Optional.of(space));
        when(availabilityWindowRepository.findBySpaceId(spaceId)).thenReturn(Collections.singletonList(mondayWindow));

        SpaceDto dto = spaceService.getById(spaceId);

        assertNotNull(dto);
        assertEquals(spaceId, dto.getId());
        assertEquals(1, dto.getPhotos().size());
        assertEquals(1, dto.getAvailabilityWindows().size());
    }

    @Test
    void getVisibleById_approvedSpace_isVisibleToAnonymousViewer() {
        space.setApproved(true);
        when(spaceRepository.findById(spaceId)).thenReturn(Optional.of(space));
        when(availabilityWindowRepository.findBySpaceId(spaceId)).thenReturn(Collections.emptyList());

        SpaceDto dto = spaceService.getVisibleById(spaceId, null, false);

        assertNotNull(dto);
        assertEquals(spaceId, dto.getId());
    }

    @Test
    void getVisibleById_pendingSpace_isHiddenFromPublic() {
        space.setApproved(false);
        when(spaceRepository.findById(spaceId)).thenReturn(Optional.of(space));

        UUID stranger = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class,
                () -> spaceService.getVisibleById(spaceId, stranger, false));
    }

    @Test
    void getVisibleById_pendingSpace_isVisibleToOwningHost() {
        space.setApproved(false);
        when(spaceRepository.findById(spaceId)).thenReturn(Optional.of(space));
        when(availabilityWindowRepository.findBySpaceId(spaceId)).thenReturn(Collections.emptyList());

        SpaceDto dto = spaceService.getVisibleById(spaceId, host.getId(), false);

        assertNotNull(dto);
        assertEquals(spaceId, dto.getId());
    }

    @Test
    void getVisibleById_pendingSpace_isVisibleToAdmin() {
        space.setApproved(false);
        when(spaceRepository.findById(spaceId)).thenReturn(Optional.of(space));
        when(availabilityWindowRepository.findBySpaceId(spaceId)).thenReturn(Collections.emptyList());

        SpaceDto dto = spaceService.getVisibleById(spaceId, UUID.randomUUID(), true);

        assertNotNull(dto);
        assertEquals(spaceId, dto.getId());
    }

    @Test
    void getAvailability_closedDay_shouldReturnEmptySlots() {
        LocalDate date = LocalDate.of(2026, 6, 16); // Tuesday
        when(spaceRepository.findById(spaceId)).thenReturn(Optional.of(space));
        when(availabilityWindowRepository.findBySpaceIdAndDayOfWeek(spaceId, DayOfWeek.TUESDAY)).thenReturn(Optional.empty());

        List<TimeSlot> slots = spaceService.getAvailability(spaceId, date);

        assertTrue(slots.isEmpty());
    }

    @Test
    void getHostSpaces_returnsHostOwnedSpaces() {
        when(spaceRepository.findByHostId(host.getId())).thenReturn(List.of(space));
        when(availabilityWindowRepository.findBySpaceId(spaceId)).thenReturn(Collections.emptyList());

        PaginatedResponse<SpaceDto> res = spaceService.getHostSpaces(host);

        assertEquals(1, res.getItems().size());
        assertEquals("Creative Studio", res.getItems().get(0).getTitle());
        assertFalse(res.isHasMore());
    }

    @Test
    void getAvailability_openDay_shouldGenerateAndMarkOverlaps() {
        LocalDate date = LocalDate.of(2026, 6, 15); // Monday
        when(spaceRepository.findById(spaceId)).thenReturn(Optional.of(space));
        when(availabilityWindowRepository.findBySpaceIdAndDayOfWeek(spaceId, DayOfWeek.MONDAY)).thenReturn(Optional.of(mondayWindow));

        Booking booking = Booking.builder()
                .id(UUID.randomUUID())
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(11, 0))
                .status(BookingStatus.CONFIRMED)
                .build();

        when(bookingRepository.findBySpaceIdAndBookingDateAndStatusIn(eq(spaceId), eq(date), anyList()))
                .thenReturn(Collections.singletonList(booking));

        List<TimeSlot> slots = spaceService.getAvailability(spaceId, date);

        assertEquals(3, slots.size()); // 9-10, 10-11, 11-12
        assertEquals("09:00", slots.get(0).getStartTime());
        assertTrue(slots.get(0).isAvailable());

        assertEquals("10:00", slots.get(1).getStartTime());
        assertFalse(slots.get(1).isAvailable());

        assertEquals("11:00", slots.get(2).getStartTime());
        assertTrue(slots.get(2).isAvailable());
    }
}
