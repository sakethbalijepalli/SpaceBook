package com.spacebook.service;

import com.spacebook.domain.*;
import com.spacebook.dto.CreateReviewRequest;
import com.spacebook.dto.PaginatedResponse;
import com.spacebook.dto.ReviewDto;
import com.spacebook.repository.BookingRepository;
import com.spacebook.repository.ReviewRepository;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private SpaceRepository spaceRepository;

    @InjectMocks
    private ReviewService reviewService;

    private User guest;
    private User host;
    private Space space;
    private Booking booking;
    private UUID bookingId;

    @BeforeEach
    void setUp() {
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

        space = Space.builder()
                .id(UUID.randomUUID())
                .host(host)
                .title("Creative Space")
                .averageRating(4.0)
                .reviewCount(1)
                .active(true)
                .build();

        bookingId = UUID.randomUUID();
        booking = Booking.builder()
                .id(bookingId)
                .guest(guest)
                .space(space)
                .bookingDate(LocalDate.now())
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(12, 0))
                .status(BookingStatus.CONFIRMED)
                .build();
    }

    @Test
    void addReview_success_shouldSaveAndRecalculateSpaceRating() {
        CreateReviewRequest request = new CreateReviewRequest(bookingId, 5, "Amazing experience!");

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(reviewRepository.existsByBookingId(bookingId)).thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenAnswer(i -> {
            Review r = i.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });
        when(reviewRepository.averageRatingBySpaceId(space.getId())).thenReturn(4.5);
        when(reviewRepository.countBySpaceId(space.getId())).thenReturn(2L);

        ReviewDto result = reviewService.addReview(request, guest);

        assertNotNull(result);
        assertEquals(5, result.getRating());
        assertEquals("Amazing experience!", result.getComment());
        assertEquals(guest.getId(), result.getGuestId());

        verify(spaceRepository, times(1)).save(argThat(s -> {
            assertEquals(4.5, s.getAverageRating());
            assertEquals(2, s.getReviewCount());
            return true;
        }));
    }

    @Test
    void addReview_bookingNotFound_shouldThrowException() {
        CreateReviewRequest request = new CreateReviewRequest(bookingId, 5, "Nice!");
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> reviewService.addReview(request, guest));
        verify(reviewRepository, never()).save(any(Review.class));
    }

    @Test
    void addReview_byNonBookingGuest_shouldThrowException() {
        CreateReviewRequest request = new CreateReviewRequest(bookingId, 5, "Nice!");
        User stranger = User.builder().id(UUID.randomUUID()).build();
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        assertThrows(IllegalStateException.class, () -> reviewService.addReview(request, stranger));
        verify(reviewRepository, never()).save(any(Review.class));
    }

    @Test
    void addReview_bookingNotConfirmedOrCompleted_shouldThrowException() {
        booking.setStatus(BookingStatus.PENDING);
        CreateReviewRequest request = new CreateReviewRequest(bookingId, 5, "Nice!");
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        assertThrows(IllegalStateException.class, () -> reviewService.addReview(request, guest));
        verify(reviewRepository, never()).save(any(Review.class));
    }

    @Test
    void addReview_alreadyReviewed_shouldThrowException() {
        CreateReviewRequest request = new CreateReviewRequest(bookingId, 5, "Nice!");
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(reviewRepository.existsByBookingId(bookingId)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> reviewService.addReview(request, guest));
        verify(reviewRepository, never()).save(any(Review.class));
    }

    @Test
    void getReviewsForSpace_shouldReturnPaginatedResponse() {
        Review review = Review.builder()
                .id(UUID.randomUUID())
                .booking(booking)
                .space(space)
                .guest(guest)
                .rating(5)
                .comment("Excellent!")
                .build();

        Page<Review> page = new PageImpl<>(Collections.singletonList(review));
        when(reviewRepository.findBySpaceIdOrderByCreatedAtDesc(eq(space.getId()), any(Pageable.class))).thenReturn(page);

        PaginatedResponse<ReviewDto> result = reviewService.getReviewsForSpace(space.getId(), 0, 10);

        assertNotNull(result);
        assertEquals(1, result.getItems().size());
        assertEquals("Excellent!", result.getItems().get(0).getComment());
        assertFalse(result.isHasMore());
    }
}
