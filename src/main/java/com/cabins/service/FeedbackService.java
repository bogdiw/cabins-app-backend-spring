package com.cabins.service;

import com.cabins.dto.CreateFeedbackRequest;
import com.cabins.dto.FeedbackResponse;
import com.cabins.entity.Feedback;
import com.cabins.entity.FeedbackCategory;
import com.cabins.entity.User;
import com.cabins.exception.BadRequestException;
import com.cabins.exception.ResourceNotFoundException;
import com.cabins.repository.FeedbackRepository;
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
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    public FeedbackResponse createFeedback(CreateFeedbackRequest request) {
        FeedbackCategory category;
        try {
            category = FeedbackCategory.valueOf(request.getCategory().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid category: " + request.getCategory());
        }

        User user = null;
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
            user = userRepository.findByUsername(auth.getName()).orElse(null);
        }

        Feedback feedback = Feedback.builder()
                .name(request.getName())
                .email(request.getEmail())
                .category(category)
                .rating(request.getRating())
                .contactBack(request.isContactBack())
                .message(request.getMessage())
                .user(user)
                .build();

        Feedback saved = feedbackRepository.save(feedback);

        emailService.sendFeedbackNotification(
                request.getName(), request.getEmail(), category.name(),
                request.getRating(), request.isContactBack(), request.getMessage()
        );

        return toResponse(saved);
    }

    public Page<FeedbackResponse> getAllFeedback(Pageable pageable) {
        return feedbackRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toResponse);
    }

    public FeedbackResponse getFeedbackById(Long id) {
        Feedback feedback = feedbackRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback not found with id: " + id));
        return toResponse(feedback);
    }

    public void deleteFeedback(Long id) {
        Feedback feedback = feedbackRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback not found with id: " + id));
        feedbackRepository.delete(feedback);
    }

    private FeedbackResponse toResponse(Feedback f) {
        return FeedbackResponse.builder()
                .id(f.getId())
                .name(f.getName())
                .email(f.getEmail())
                .category(f.getCategory().name())
                .rating(f.getRating())
                .contactBack(f.isContactBack())
                .message(f.getMessage())
                .username(f.getUser() != null ? f.getUser().getUsername() : null)
                .createdAt(f.getCreatedAt())
                .build();
    }
}
