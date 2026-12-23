package com.spacebook.service;

import com.spacebook.domain.*;
import com.spacebook.dto.*;
import com.spacebook.repository.BookingRepository;
import com.spacebook.repository.ReviewRepository;
import com.spacebook.repository.SpaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private SpaceRepository spaceRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private SpaceService spaceService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private RazorpayOrderService razorpayOrderService;

    private BookingService bookingService;

    private User guest;
    private User host;
    private Space space;
    private UUID spaceId;
    private UUID bookingId;

    @BeforeEach
    void setUp() {
        bookingService = new BookingService(bookingRepository, spaceRepository, reviewRepository, spaceService, notificationService, razorpayOrderService, 10);

        guest = User.builder()
                .id(UUID.randomUUID())
                .phone("+919876543210")
                .fullName("Guest User")
                .role(UserRole.GUEST)
                .verified(true)
                .build();

        host = User.builder()
                .id(UUID.randomUUID())
                .phone("+919999999999")
                .fullName("Host User")
                .role(UserRole.HOST)
                .verified(true)
                .build();

        spaceId = UUID.randomUUID();
        space = Space.builder()
                .id(spaceId)
                .host(host)
                .title("Rehearsal Room")
                .description("Perfect for bands")
                .category(SpaceCategory.MUSIC_REHEARSAL)
                .city(City.BANGALORE)
                .pricePerHour(100000) // 1000 INR (100000 paise)
                .minHours(2)
                .maxCapacity(10)
                .active(true)
                .build();

        bookingId = UUID.randomUUID();
    }

    @Test
    void createBooking_success_shouldCalculatePricingAndSave() {
        BookingCreateRequest request = BookingCreateRequest.builder()
                .spaceId(spaceId)
                // Monday, June 15, 2026 10:00:00 IST = 2026-06-15T04:30:00Z UTC
                .startTime(Instant.parse("2026-06-15T04:30:00Z"))
                // Monday, June 15, 2026 13:00:00 IST = 2026-06-15T07:30:00Z UTC
                .endTime(Instant.parse("2026-06-15T07:30:00Z"))
                .durationHours(3)
                .build();

        when(spaceRepository.findByIdForUpdate(spaceId)).thenReturn(Optional.of(space));
        when(bookingRepository.hasOverlap(eq(spaceId), eq(LocalDate.of(2026, 6, 15)), eq(LocalTime.of(10, 0)), eq(LocalTime.of(13, 0))))
                .thenReturn(false);

        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking b = invocation.getArgument(0);
            b.setId(bookingId);
            return b;
        });
        // No keys configured -> the service returns a mock order id (default local behavior).
        when(razorpayOrderService.createOrder(anyInt(), eq("INR"), anyString()))
                .thenReturn("order_mock_test1234567");

        BookingCreateResponse response = bookingService.createBooking(request, guest);

        assertNotNull(response);
        assertEquals(bookingId, response.getBookingId());
        assertEquals("INR", response.getCurrency());
        // 3 hours * 100000 paise = 300000 paise
        assertEquals(300000, response.getAmount());
        assertNotNull(response.getRazorpayOrderId());
        assertTrue(response.getRazorpayOrderId().startsWith("order_mock_"));

        verify(bookingRepository, times(1)).save(argThat(booking -> {
            assertEquals(guest, booking.getGuest());
            assertEquals(space, booking.getSpace());
            assertEquals(LocalDate.of(2026, 6, 15), booking.getBookingDate());
            assertEquals(LocalTime.of(10, 0), booking.getStartTime());
            assertEquals(LocalTime.of(13, 0), booking.getEndTime());
            assertEquals(3, booking.getDurationHours());
            assertEquals(300000, booking.getTotalAmount());
            assertEquals(30000, booking.getPlatformFee()); // 10%
            assertEquals(270000, booking.getHostPayout()); // 90%
            assertEquals(BookingStatus.PENDING, booking.getStatus());
            return true;
        }));
    }

    @Test
    void createBooking_spaceNotFound_shouldThrowException() {
        BookingCreateRequest request = BookingCreateRequest.builder()
                .spaceId(spaceId)
                .startTime(Instant.parse("2026-06-15T04:30:00Z"))
                .endTime(Instant.parse("2026-06-15T07:30:00Z"))
                .durationHours(3)
                .build();

        when(spaceRepository.findByIdForUpdate(spaceId)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> bookingService.createBooking(request, guest));
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void createBooking_spaceInactive_shouldThrowException() {
        space.setActive(false);
        BookingCreateRequest request = BookingCreateRequest.builder()
                .spaceId(spaceId)
                .startTime(Instant.parse("2026-06-15T04:30:00Z"))
                .endTime(Instant.parse("2026-06-15T07:30:00Z"))
                .durationHours(3)
                .build();

        when(spaceRepository.findByIdForUpdate(spaceId)).thenReturn(Optional.of(space));

        assertThrows(IllegalArgumentException.class, () -> bookingService.createBooking(request, guest));
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void createBooking_durationTooShort_shouldThrowException() {
        BookingCreateRequest request = BookingCreateRequest.builder()
                .spaceId(spaceId)
                .startTime(Instant.parse("2026-06-15T04:30:00Z"))
                .endTime(Instant.parse("2026-06-15T05:30:00Z"))
                .durationHours(1) // space.minHours is 2
                .build();

        when(spaceRepository.findByIdForUpdate(spaceId)).thenReturn(Optional.of(space));

        assertThrows(IllegalArgumentException.class, () -> bookingService.createBooking(request, guest));
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void createBooking_doubleBooking_shouldThrowException() {
        BookingCreateRequest request = BookingCreateRequest.builder()
                .spaceId(spaceId)
                .startTime(Instant.parse("2026-06-15T04:30:00Z"))
                .endTime(Instant.parse("2026-06-15T07:30:00Z"))
                .durationHours(3)
                .build();

        when(spaceRepository.findByIdForUpdate(spaceId)).thenReturn(Optional.of(space));
        when(bookingRepository.hasOverlap(eq(spaceId), eq(LocalDate.of(2026, 6, 15)), eq(LocalTime.of(10, 0)), eq(LocalTime.of(13, 0))))
                .thenReturn(true);

        assertThrows(IllegalStateException.class, () -> bookingService.createBooking(request, guest));
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    private Booking bookingWaitingForPayment(BookingStatus status) {
        Booking booking = Booking.builder()
                .id(bookingId)
                .guest(guest)
                .space(space)
                .status(status)
                .razorpayOrderId("order_1")
                .build();
        when(bookingRepository.findByIdForUpdate(bookingId)).thenReturn(Optional.of(booking));
        return booking;
    }

    @Test
    void confirmBooking_genuinePayment_shouldConfirm() {
        Booking booking = bookingWaitingForPayment(BookingStatus.PENDING);
        when(razorpayOrderService.isGenuinePayment("order_1", "pay_1", "sig")).thenReturn(true);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));
        when(spaceService.convertToDto(any(Space.class))).thenReturn(new SpaceDto());

        BookingDto result = bookingService.confirmBooking(bookingId, "pay_1", "sig", guest);

        assertEquals(BookingStatus.CONFIRMED, result.getStatus());
        assertEquals("pay_1", booking.getRazorpayPaymentId());
    }

    @Test
    void confirmBooking_forgedPayment_shouldStayPending() {
        Booking booking = bookingWaitingForPayment(BookingStatus.PENDING);

        assertThrows(IllegalStateException.class,
                () -> bookingService.confirmBooking(bookingId, "pay_made_up", null, guest));
        assertEquals(BookingStatus.PENDING, booking.getStatus());
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void confirmBooking_bySomeoneElse_shouldBeRefused() {
        Booking booking = bookingWaitingForPayment(BookingStatus.PENDING);

        assertThrows(IllegalStateException.class,
                () -> bookingService.confirmBooking(bookingId, "pay_1", "sig", host));
        assertEquals(BookingStatus.PENDING, booking.getStatus());
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void confirmBooking_afterTheWebhook_shouldReturnTheBookingUnchanged() {
        Booking booking = bookingWaitingForPayment(BookingStatus.CONFIRMED);
        booking.setRazorpayPaymentId("pay_1");
        when(razorpayOrderService.isGenuinePayment("order_1", "pay_1", "sig")).thenReturn(true);
        when(spaceService.convertToDto(any(Space.class))).thenReturn(new SpaceDto());

        assertEquals(BookingStatus.CONFIRMED,
                bookingService.confirmBooking(bookingId, "pay_1", "sig", guest).getStatus());
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void confirmBooking_cancelled_shouldThrowException() {
        bookingWaitingForPayment(BookingStatus.CANCELLED_GUEST);
        when(razorpayOrderService.isGenuinePayment("order_1", "pay_1", "sig")).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> bookingService.confirmBooking(bookingId, "pay_1", "sig", guest));
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void cancelBooking_byGuest_shouldCancelAndStatusBeCancelledGuest() {
        Booking booking = Booking.builder()
                .id(bookingId)
                .guest(guest)
                .space(space)
                .status(BookingStatus.CONFIRMED)
                .build();

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));
        when(spaceService.convertToDto(any(Space.class))).thenReturn(new SpaceDto());

        BookingDto result = bookingService.cancelBooking(bookingId, "Plans changed", guest);

        assertNotNull(result);
        assertEquals(BookingStatus.CANCELLED_GUEST, result.getStatus());
        verify(bookingRepository, times(1)).save(argThat(b -> {
            assertEquals(BookingStatus.CANCELLED_GUEST, b.getStatus());
            assertEquals("Plans changed", b.getCancellationReason());
            return true;
        }));
        ArgumentCaptor<BookingNotificationContext> ctxCaptor =
                ArgumentCaptor.forClass(BookingNotificationContext.class);
        verify(notificationService).notifyBookingCancelled(ctxCaptor.capture());
        assertEquals(BookingStatus.CANCELLED_GUEST, ctxCaptor.getValue().status());
    }

    @Test
    void cancelBooking_byHost_shouldCancelAndStatusBeCancelledHost() {
        Booking booking = Booking.builder()
                .id(bookingId)
                .guest(guest)
                .space(space)
                .status(BookingStatus.CONFIRMED)
                .build();

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));
        when(spaceService.convertToDto(any(Space.class))).thenReturn(new SpaceDto());

        BookingDto result = bookingService.cancelBooking(bookingId, "Studio maintenance", host);

        assertNotNull(result);
        assertEquals(BookingStatus.CANCELLED_HOST, result.getStatus());
        verify(bookingRepository, times(1)).save(argThat(b -> {
            assertEquals(BookingStatus.CANCELLED_HOST, b.getStatus());
            assertEquals("Studio maintenance", b.getCancellationReason());
            return true;
        }));
        ArgumentCaptor<BookingNotificationContext> ctxCaptor =
                ArgumentCaptor.forClass(BookingNotificationContext.class);
        verify(notificationService).notifyBookingCancelled(ctxCaptor.capture());
        assertEquals(BookingStatus.CANCELLED_HOST, ctxCaptor.getValue().status());
    }

    @Test
    void cancelBooking_byAdmin_shouldCancelAndStatusBeCancelledAdmin() {
        Booking booking = Booking.builder()
                .id(bookingId)
                .guest(guest)
                .space(space)
                .status(BookingStatus.CONFIRMED)
                .build();

        User admin = User.builder().id(UUID.randomUUID()).role(UserRole.ADMIN).build();

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));
        when(spaceService.convertToDto(any(Space.class))).thenReturn(new SpaceDto());

        BookingDto result = bookingService.cancelBooking(bookingId, "Policy violation", admin);

        assertNotNull(result);
        assertEquals(BookingStatus.CANCELLED_ADMIN, result.getStatus());
        verify(bookingRepository, times(1)).save(argThat(b -> {
            assertEquals(BookingStatus.CANCELLED_ADMIN, b.getStatus());
            assertEquals("Policy violation", b.getCancellationReason());
            return true;
        }));
        ArgumentCaptor<BookingNotificationContext> ctxCaptor =
                ArgumentCaptor.forClass(BookingNotificationContext.class);
        verify(notificationService).notifyBookingCancelled(ctxCaptor.capture());
        assertEquals(BookingStatus.CANCELLED_ADMIN, ctxCaptor.getValue().status());
    }

    @Test
    void cancelBooking_byUnauthorizedUser_shouldThrowException() {
        Booking booking = Booking.builder()
                .id(bookingId)
                .guest(guest)
                .space(space)
                .status(BookingStatus.CONFIRMED)
                .build();

        User stranger = User.builder().id(UUID.randomUUID()).role(UserRole.GUEST).build();

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        assertThrows(IllegalStateException.class, () -> bookingService.cancelBooking(bookingId, "Hacker try", stranger));
        verify(bookingRepository, never()).save(any(Booking.class));
        verify(notificationService, never()).notifyBookingCancelled(any());
    }

    @Test
    void cancelBooking_completedBooking_shouldThrowException() {
        Booking booking = Booking.builder()
                .id(bookingId)
                .guest(guest)
                .space(space)
                .status(BookingStatus.COMPLETED)
                .build();

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        assertThrows(IllegalStateException.class, () -> bookingService.cancelBooking(bookingId, "Cannot cancel completed", guest));
        verify(bookingRepository, never()).save(any(Booking.class));
        verify(notificationService, never()).notifyBookingCancelled(any());
    }

    @Test
    void getById_success_guestAndHostAndAdminAccess() {
        Booking booking = Booking.builder()
                .id(bookingId)
                .guest(guest)
                .space(space)
                .status(BookingStatus.CONFIRMED)
                .build();

        User admin = User.builder().id(UUID.randomUUID()).role(UserRole.ADMIN).build();
        User stranger = User.builder().id(UUID.randomUUID()).role(UserRole.GUEST).build();

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(spaceService.convertToDto(any(Space.class))).thenReturn(new SpaceDto());

        // Guest check
        assertNotNull(bookingService.getById(bookingId, guest));
        // Host check
        assertNotNull(bookingService.getById(bookingId, host));
        // Admin check
        assertNotNull(bookingService.getById(bookingId, admin));

        // Stranger check
        assertThrows(IllegalStateException.class, () -> bookingService.getById(bookingId, stranger));
    }

    @Test
    void getGuestBookings_shouldReturnPaginatedBookings() {
        Booking booking = Booking.builder()
                .id(bookingId)
                .guest(guest)
                .space(space)
                .status(BookingStatus.CONFIRMED)
                .build();

        Page<Booking> page = new PageImpl<>(Collections.singletonList(booking));
        when(bookingRepository.findByGuestIdOrderByCreatedAtDesc(eq(guest.getId()), any(Pageable.class))).thenReturn(page);
        when(spaceService.convertToDto(any(Space.class))).thenReturn(new SpaceDto());

        PaginatedResponse<BookingDto> result = bookingService.getGuestBookings(guest, 0, 10);

        assertNotNull(result);
        assertEquals(1, result.getItems().size());
        assertFalse(result.isHasMore());
    }

    @Test
    void getHostBookings_shouldReturnPaginatedBookings() {
        Booking booking = Booking.builder()
                .id(bookingId)
                .guest(guest)
                .space(space)
                .status(BookingStatus.CONFIRMED)
                .build();

        Page<Booking> page = new PageImpl<>(Collections.singletonList(booking));
        when(bookingRepository.findBySpaceHostIdOrderByCreatedAtDesc(eq(host.getId()), any(Pageable.class))).thenReturn(page);
        when(spaceService.convertToDto(any(Space.class))).thenReturn(new SpaceDto());

        PaginatedResponse<BookingDto> result = bookingService.getHostBookings(host, 0, 10);

        assertNotNull(result);
        assertEquals(1, result.getItems().size());
        assertFalse(result.isHasMore());
    }
}
