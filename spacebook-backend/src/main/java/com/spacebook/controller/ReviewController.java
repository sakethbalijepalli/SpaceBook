package com.spacebook.controller;

import com.spacebook.domain.User;
import com.spacebook.dto.ApiResponse;
import com.spacebook.dto.CreateReviewRequest;
import com.spacebook.dto.PaginatedResponse;
import com.spacebook.dto.ReviewDto;
import com.spacebook.repository.UserRepository;
import com.spacebook.security.UserPrincipal;
import com.spacebook.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
public class ReviewController {

    private final ReviewService reviewService;
    private final UserRepository userRepository;

    public ReviewController(ReviewService reviewService, UserRepository userRepository) {
        this.reviewService = reviewService;
        this.userRepository = userRepository;
    }

    @GetMapping("/spaces/{spaceId}/reviews")
    public ResponseEntity<ApiResponse<PaginatedResponse<ReviewDto>>> getSpaceReviews(
            @PathVariable UUID spaceId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        PaginatedResponse<ReviewDto> response = reviewService.getReviewsForSpace(spaceId, page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping("/reviews")
    public ResponseEntity<ApiResponse<ReviewDto>> addReview(
            @Valid @RequestBody CreateReviewRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        if (userPrincipal == null) {
            return ResponseEntity.status(401).build();
        }
        User guest = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new IllegalArgumentException("Guest user not found"));

        try {
            ReviewDto review = reviewService.addReview(request, guest);
            return ResponseEntity.ok(ApiResponse.ok(review));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error("BAD_REQUEST", ex.getMessage()));
        }
    }
}
