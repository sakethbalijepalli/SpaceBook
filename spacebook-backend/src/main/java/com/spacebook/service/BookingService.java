package com.spacebook.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spacebook.domain.*;
import com.spacebook.dto.*;
import com.spacebook.repository.AuditLogRepository;
import com.spacebook.repository.BookingRepository;
import com.spacebook.repository.ReviewRepository;
import com.spacebook.repository.SpaceRepository;
import com.spacebook.util.AuditPayload;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Application service for creating, confirming, cancelling, and querying bookings, including pricing
 * and post-commit notification dispatch.
 */
@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final SpaceRepository spaceRepository;
    private final ReviewRepository reviewRepository;
    private final AuditLogRepository auditLogRepository;
    private final SpaceService spaceService;
    private final NotificationService notificationService;
    private final RazorpayOrderService razorpayOrderService;
    private final ObjectMapper objectMapper;
    private final int platformFeePercent;

    /**
     * Creates a booking service with its repositories, notification support, and pricing configuration.
     *
     * @param bookingRepository    the booking repository
     * @param spaceRepository      the space repository
     * @param reviewRepository     the review repository (used to derive whether a booking has a review)
     * @param auditLogRepository   the audit log repository (used to record admin cancellations)
     * @param spaceService         the space service
     * @param notificationService  the notification service
     * @param razorpayOrderService the Razorpay order service used to create payment orders
     * @param objectMapper         the shared Jackson mapper, used to serialize audit payloads
     * @param platformFeePercent   the platform fee percentage used for pricing calculations
     */
    public BookingService(
            BookingRepository bookingRepository,
            SpaceRepository spaceRepository,
            ReviewRepository reviewRepository,
            AuditLogRepository auditLogRepository,
            SpaceService spaceService,
            NotificationService notificationService,
            RazorpayOrderService razorpayOrderService,
            ObjectMapper objectMapper,
            @Value("${spacebook.platform.fee-percent:10}") int platformFeePercent) {
        this.bookingRepository = bookingRepository;
        this.spaceRepository = spaceRepository;
        this.reviewRepository = reviewRepository;
        this.auditLogRepository = auditLogRepository;
        this.spaceService = spaceService;
        this.notificationService = notificationService;
        this.razorpayOrderService = razorpayOrderService;
        this.objectMapper = objectMapper;
        this.platformFeePercent = platformFeePercent;
    }

    /**
     * Creates a pending booking after validating availability, then computes pricing and a payment order.
     *
     * @param request the booking request with space, times, and duration
     * @param guest   the user making the booking
     * @return the created booking with its payment order details
     * @throws IllegalArgumentException if the space is missing, inactive, or the duration is too short
     * @throws IllegalStateException    if the requested slot overlaps an existing booking
     */
    @Transactional
    public BookingCreateResponse createBooking(BookingCreateRequest request, User guest) {
        Space space = spaceRepository.findByIdForUpdate(request.getSpaceId())
                .orElseThrow(() -> new IllegalArgumentException("Space not found"));

        if (!space.isActive()) {
            throw new IllegalArgumentException("This space is currently inactive");
        }

        // Convert Instant to Asia/Kolkata (IST)
        ZoneId ist = ZoneId.of("Asia/Kolkata");
        ZonedDateTime startZoned = request.getStartTime().atZone(ist);
        ZonedDateTime endZoned = request.getEndTime().atZone(ist);

        LocalDate bookingDate = startZoned.toLocalDate();
        LocalTime startTime = startZoned.toLocalTime();
        LocalTime endTime = endZoned.toLocalTime();

        int duration = request.getDurationHours();
        if (duration < space.getMinHours()) {
            throw new IllegalArgumentException("Booking duration must be at least " + space.getMinHours() + " hours");
        }

        // Check for double bookings
        boolean hasOverlap = bookingRepository.hasOverlap(space.getId(), bookingDate, startTime, endTime);
        if (hasOverlap) {
            throw new IllegalStateException("The selected time slot is already booked");
        }

        // Calculate pricing in paise
        int pricePerHour = space.getPricePerHour();
        int totalAmount = pricePerHour * duration;
        int platformFee = (totalAmount * platformFeePercent) / 100;
        int hostPayout = totalAmount - platformFee;

        // Create a Razorpay order (real in test/live mode, mock id when unconfigured)
        String receipt = "rcpt_" + UUID.randomUUID().toString().replace("-", "").substring(0, 18);
        String razorpayOrderId = razorpayOrderService.createOrder(totalAmount, "INR", receipt);

        Booking booking = Booking.builder()
                .guest(guest)
                .space(space)
                .bookingDate(bookingDate)
                .startTime(startTime)
                .endTime(endTime)
                .durationHours(duration)
                .totalAmount(totalAmount)
                .platformFee(platformFee)
                .hostPayout(hostPayout)
                .status(BookingStatus.PENDING)
                .razorpayOrderId(razorpayOrderId)
                .build();

        Booking savedBooking = bookingRepository.save(booking);

        return BookingCreateResponse.builder()
                .bookingId(savedBooking.getId())
                .razorpayOrderId(razorpayOrderId)
                .amount(totalAmount)
                .currency("INR")
                .build();
    }

    /**
     * Confirms a pending booking against a captured payment.
     *
     * @param id                the booking identifier
     * @param razorpayPaymentId the payment identifier to record
     * @return the confirmed booking details
     * @throws IllegalStateException if the booking is not pending confirmation
     */
    @Transactional
    public BookingDto confirmBooking(UUID id, String razorpayPaymentId) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalStateException("Booking is not pending confirmation");
        }

        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setRazorpayPaymentId(razorpayPaymentId);
        Booking saved = bookingRepository.save(booking);

        return convertToDto(saved);
    }

    /**
     * Cancels a booking and sends a cancellation notification.
     *
     * @param  id        the booking identifier
     * @param  reason    the cancellation reason
     * @param  user      the user requesting the cancellation (guest, host, or admin)
     * @param  ipAddress the client IP the request originated from, or {@code null} if unknown;
     *                   only recorded when the cancellation is admin-initiated
     * @return           the updated booking details
     */
    @Transactional
    public BookingDto cancelBooking(UUID id, String reason, User user, String ipAddress) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));

        boolean isGuest = booking.getGuest().getId().equals(user.getId());
        boolean isHost = booking.getSpace().getHost().getId().equals(user.getId());
        boolean isAdmin = user.getRole() == UserRole.ADMIN;

        if (!isGuest && !isHost && !isAdmin) {
            throw new IllegalStateException("You do not have permission to cancel this booking");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED_GUEST ||
            booking.getStatus() == BookingStatus.CANCELLED_HOST ||
            booking.getStatus() == BookingStatus.CANCELLED_ADMIN ||
            booking.getStatus() == BookingStatus.COMPLETED) {
            throw new IllegalStateException("Booking cannot be cancelled in status: " + booking.getStatus());
        }

        // Attribute the cancellation to the acting party. The guest/host checks take precedence so an
        // admin who is also the guest or host is still recorded as such; a pure admin gets CANCELLED_ADMIN.
        BookingStatus cancelStatus = isGuest ? BookingStatus.CANCELLED_GUEST
                : isHost ? BookingStatus.CANCELLED_HOST
                : BookingStatus.CANCELLED_ADMIN;
        booking.setStatus(cancelStatus);
        booking.setCancellationReason(reason);
        Booking saved = bookingRepository.save(booking);

        // Admin cancellations are a privileged action and get an audit trail, mirroring
        // AdminService.approveSpace. Guest/host self-service cancellations don't need one.
        if (cancelStatus == BookingStatus.CANCELLED_ADMIN) {
            auditLogRepository.save(AuditLog.builder()
                    .actorId(user.getId())
                    .action("CANCEL_BOOKING")
                    .entityType("BOOKING")
                    .entityId(saved.getId())
                    .payload(AuditPayload.toJson(objectMapper, Map.of("reason", reason == null ? "" : reason)))
                    .ipAddress(ipAddress)
                    .build());
        }

        // Build context while session is open, then dispatch async notification
        BookingNotificationContext ctx = new BookingNotificationContext(
                saved.getId().toString(),
                saved.getSpace().getTitle(),
                saved.getGuest().getFullName(),
                saved.getGuest().getPhone(),
                saved.getGuest().getEmail(),
                saved.getSpace().getHost().getFullName(),
                saved.getSpace().getHost().getPhone(),
                saved.getSpace().getHost().getEmail(),
                saved.getBookingDate(),
                saved.getStartTime(),
                saved.getEndTime(),
                saved.getTotalAmount(),
                cancelStatus
        );
        runAfterCommit(() -> notificationService.notifyBookingCancelled(ctx));

        return convertToDto(saved);
    }

    /**
     * Runs the given action only after the current transaction commits, so a cancellation
     * notification is never sent for a booking whose transaction later rolls back. If no
     * transaction is active (e.g. in unit tests) the action runs immediately.
     *
     * @param action the action to run after commit
     */
    private void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    /**
     * Retrieves a booking, ensuring the requester is its guest, the space host, or an admin.
     *
     * @param id   the booking identifier
     * @param user the requesting user
     * @return the booking details
     * @throws IllegalStateException if the user is not authorized to view the booking
     */
    @Transactional(readOnly = true)
    public BookingDto getById(UUID id, User user) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));

        boolean isGuest = booking.getGuest().getId().equals(user.getId());
        boolean isHost = booking.getSpace().getHost().getId().equals(user.getId());
        boolean isAdmin = user.getRole() == UserRole.ADMIN;

        if (!isGuest && !isHost && !isAdmin) {
            throw new IllegalStateException("Access denied to this booking details");
        }

        return convertToDto(booking);
    }

    /**
     * Returns a page of the given guest's bookings, most recent first.
     *
     * @param guest the guest whose bookings to list
     * @param page  the zero-based page index
     * @param size  the page size
     * @return the paginated bookings
     */
    @Transactional(readOnly = true)
    public PaginatedResponse<BookingDto> getGuestBookings(User guest, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Booking> bookingPage = bookingRepository.findByGuestIdOrderByCreatedAtDesc(guest.getId(), pageable);

        List<BookingDto> dtos = bookingPage.getContent().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());

        String nextCursor = bookingPage.hasNext() ? String.valueOf(page + 1) : null;

        return PaginatedResponse.<BookingDto>builder()
                .items(dtos)
                .cursor(nextCursor)
                .hasMore(bookingPage.hasNext())
                .build();
    }

    /**
     * Returns a page of bookings across the given host's spaces, most recent first.
     *
     * @param host the host whose spaces' bookings to list
     * @param page the zero-based page index
     * @param size the page size
     * @return the paginated bookings
     */
    @Transactional(readOnly = true)
    public PaginatedResponse<BookingDto> getHostBookings(User host, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Booking> bookingPage = bookingRepository.findBySpaceHostIdOrderByCreatedAtDesc(host.getId(), pageable);

        List<BookingDto> dtos = bookingPage.getContent().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());

        String nextCursor = bookingPage.hasNext() ? String.valueOf(page + 1) : null;

        return PaginatedResponse.<BookingDto>builder()
                .items(dtos)
                .cursor(nextCursor)
                .hasMore(bookingPage.hasNext())
                .build();
    }

    /**
     * Converts a booking entity into its API DTO, including guest, space, and review presence.
     *
     * @param booking the booking to convert
     * @return the populated booking DTO
     */
    public BookingDto convertToDto(Booking booking) {
        UserDto guestDto = UserDto.builder()
                .id(booking.getGuest().getId())
                .phone(booking.getGuest().getPhone())
                .fullName(booking.getGuest().getFullName())
                .email(booking.getGuest().getEmail())
                .role(booking.getGuest().getRole())
                .verified(booking.getGuest().isVerified())
                .avatarUrl(booking.getGuest().getAvatarUrl())
                .build();

        SpaceDto spaceDto = spaceService.convertToDto(booking.getSpace());

        return BookingDto.builder()
                .id(booking.getId())
                .spaceId(booking.getSpace().getId())
                .bookingDate(booking.getBookingDate())
                .startTime(booking.getStartTime())
                .endTime(booking.getEndTime())
                .durationHours(booking.getDurationHours())
                .totalAmount(booking.getTotalAmount())
                .platformFee(booking.getPlatformFee())
                .hostPayout(booking.getHostPayout())
                .status(booking.getStatus())
                .razorpayOrderId(booking.getRazorpayOrderId())
                .hasReview(reviewRepository.existsByBookingId(booking.getId()))
                .space(spaceDto)
                .guest(guestDto)
                .build();
    }
}
