package com.uniflow.backend.exam.api;

import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.exam.application.ReviewService;
import com.uniflow.shared.dto.ReviewCardResponse;
import com.uniflow.shared.dto.CardReviewRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/modules/{moduleId}/review-cards")
    @PreAuthorize("hasRole('STUDENT')")
    public List<ReviewCardResponse> dueCards(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID moduleId,
            @RequestParam(value = "limit", defaultValue = "20") int limit
    ) {
        return reviewService.dueCards(principal, moduleId, limit);
    }

    @PostMapping("/review-cards/{cardId}/review")
    @PreAuthorize("hasRole('STUDENT')")
    public ReviewCardResponse review(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID cardId,
            @Valid @RequestBody CardReviewRequest request
    ) {
        return reviewService.review(principal, cardId, request);
    }
}
