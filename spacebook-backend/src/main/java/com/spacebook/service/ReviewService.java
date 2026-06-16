package com.spacebook.service;

import com.spacebook.domain.Booking;
import com.spacebook.domain.BookingStatus;
import com.spacebook.domain.Review;
import com.spacebook.domain.Space;
import com.spacebook.domain.User;
import com.spacebook.dto.PaginatedResponse;
import com.spacebook.dto.ReviewDto;
import com.spacebook.dto.CreateReviewRequest;
import com.spacebook.dto.UserDto;
import com.spacebook.repository.BookingRepository;
import com.spacebook.repository.ReviewRepository;
import com.spacebook.repository.SpaceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final SpaceRepository spaceRepository;

    public ReviewService(ReviewRepository reviewRepository,
                         BookingRepository bookingRepository,
                         SpaceRepository spaceRepository) {
        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
        this.spaceRepository = spaceRepository;
    }

    @Transactional
    public ReviewDto addReview(CreateReviewRequest request, User guest) {
        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));

        if (!booking.getGuest().getId().equals(guest.getId())) {
            throw new IllegalStateException("Only the booking guest can write a review");
        }

        if (booking.getStatus() != BookingStatus.CONFIRMED && booking.getStatus() != BookingStatus.COMPLETED) {
            throw new IllegalStateException("You can only review a confirmed or completed booking");
        }

        if (reviewRepository.existsByBookingId(booking.getId())) {
            throw new IllegalStateException("Review already submitted for this booking");
        }

        Review review = Review.builder()
                .booking(booking)
                .space(booking.getSpace())
                .guest(guest)
                .rating(request.getRating())
                .comment(request.getComment())
                .build();

        Review saved = reviewRepository.save(review);

        // Update space rating & count
        Space space = booking.getSpace();
        Double avgRating = reviewRepository.averageRatingBySpaceId(space.getId());
        long count = reviewRepository.countBySpaceId(space.getId());
        space.setAverageRating(avgRating != null ? avgRating : 0.0);
        space.setReviewCount((int) count);
        spaceRepository.save(space);

        return convertToDto(saved);
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<ReviewDto> getReviewsForSpace(UUID spaceId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Review> reviewPage = reviewRepository.findBySpaceIdOrderByCreatedAtDesc(spaceId, pageable);

        List<ReviewDto> dtos = reviewPage.getContent().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());

        String nextCursor = reviewPage.hasNext() ? String.valueOf(page + 1) : null;

        return PaginatedResponse.<ReviewDto>builder()
                .items(dtos)
                .cursor(nextCursor)
                .hasMore(reviewPage.hasNext())
                .build();
    }

    private ReviewDto convertToDto(Review review) {
        UserDto guestDto = UserDto.builder()
                .id(review.getGuest().getId())
                .phone(review.getGuest().getPhone())
                .fullName(review.getGuest().getFullName())
                .email(review.getGuest().getEmail())
                .role(review.getGuest().getRole())
                .verified(review.getGuest().isVerified())
                .avatarUrl(review.getGuest().getAvatarUrl())
                .build();

        return ReviewDto.builder()
                .id(review.getId())
                .bookingId(review.getBooking().getId())
                .guestId(review.getGuest().getId())
                .spaceId(review.getSpace().getId())
                .rating(review.getRating())
                .comment(review.getComment())
                .guest(guestDto)
                .createdAt(review.getCreatedAt())
                .build();
    }
}
