package com.cabins.service;

import com.cabins.dto.*;
import com.cabins.entity.*;
import com.cabins.exception.ConflictException;
import com.cabins.exception.ForbiddenException;
import com.cabins.exception.ResourceNotFoundException;
import com.cabins.repository.CabinRepository;
import com.cabins.repository.ReviewRepository;
import com.cabins.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final CabinRepository cabinRepository;
    private final UserRepository userRepository;

    public Page<ReviewResponse> getReviewsByCabin(Long cabinId, Pageable pageable) {
        cabinRepository.findById(cabinId)
                .orElseThrow(() -> new ResourceNotFoundException("Cabin not found with id: " + cabinId));
        return reviewRepository.findByCabinId(cabinId, pageable).map(this::toResponse);
    }

    public ReviewResponse createReview(CreateReviewRequest request) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Cabin cabin = cabinRepository.findById(request.getCabinId())
                .orElseThrow(() -> new ResourceNotFoundException("Cabin not found with id: " + request.getCabinId()));

        if (reviewRepository.existsByCabinIdAndUserId(cabin.getId(), user.getId())) {
            throw new ConflictException("You have already reviewed this cabin");
        }

        Review review = Review.builder()
                .cabin(cabin)
                .user(user)
                .rating(request.getRating())
                .comment(request.getComment())
                .build();

        return toResponse(reviewRepository.save(review));
    }

    public ReviewResponse updateReview(Long id, UpdateReviewRequest request) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + id));

        if (!review.getUser().getUsername().equals(username)) {
            throw new ForbiddenException("You can only update your own reviews");
        }

        if (request.getRating() != null) review.setRating(request.getRating());
        if (request.getComment() != null) review.setComment(request.getComment());

        return toResponse(reviewRepository.save(review));
    }

    public void deleteReview(Long id) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + id));

        User currentUser = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!review.getUser().getUsername().equals(username) && !currentUser.getRole().name().equals("ADMIN")) {
            throw new ForbiddenException("You can only delete your own reviews");
        }

        reviewRepository.delete(review);
    }

    private ReviewResponse toResponse(Review review) {
        return ReviewResponse.builder()
                .id(review.getId())
                .cabinId(review.getCabin().getId())
                .userId(review.getUser().getId())
                .username(review.getUser().getUsername())
                .rating(review.getRating())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .build();
    }
}
