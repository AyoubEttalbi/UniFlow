package com.uniflow.backend.exam.api;

import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.exam.application.QuizService;
import com.uniflow.shared.dto.AnswerRequest;
import com.uniflow.shared.dto.AttemptResponse;
import com.uniflow.shared.dto.AttemptResultResponse;
import com.uniflow.shared.dto.QuizRequest;
import com.uniflow.shared.dto.QuizResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @PostMapping("/material-versions/{versionId}/quizzes")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public QuizResponse generate(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID versionId,
            @Valid @RequestBody QuizRequest request
    ) {
        return quizService.generate(principal, versionId, request);
    }

    @GetMapping("/modules/{moduleId}/quizzes")
    public List<QuizResponse> list(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID moduleId
    ) {
        return quizService.list(principal, moduleId);
    }

    @PostMapping("/quizzes/{quizId}/attempts")
    @PreAuthorize("hasRole('STUDENT')")
    public AttemptResponse start(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID quizId
    ) {
        return quizService.startAttempt(principal, quizId);
    }

    @PostMapping("/attempts/{attemptId}/answers")
    @PreAuthorize("hasRole('STUDENT')")
    public AttemptResultResponse submit(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID attemptId,
            @Valid @RequestBody List<AnswerRequest> answers
    ) {
        return quizService.submitAttempt(principal, attemptId, answers);
    }

    @GetMapping("/modules/{moduleId}/quiz-attempts")
    @PreAuthorize("hasRole('STUDENT')")
    public List<com.uniflow.shared.dto.AttemptHistoryResponse> history(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID moduleId
    ) {
        return quizService.history(principal, moduleId);
    }

    @GetMapping("/modules/{moduleId}/weak-topics")
    @PreAuthorize("hasRole('STUDENT')")
    public List<com.uniflow.shared.dto.WeakTopicResponse> weakTopics(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID moduleId
    ) {
        return quizService.weakTopics(principal, moduleId);
    }
}
