package com.uniflow.backend.exam.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.backend.academic.application.AcademicCatalog;
import com.uniflow.backend.academic.application.ModuleInfo;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.exam.domain.Answer;
import com.uniflow.backend.exam.domain.AnswerGrader;
import com.uniflow.backend.exam.domain.AttemptStatus;
import com.uniflow.backend.exam.domain.ConceptMastery;
import com.uniflow.backend.exam.domain.Quiz;
import com.uniflow.backend.exam.domain.QuizAttempt;
import com.uniflow.backend.exam.domain.QuizDifficulty;
import com.uniflow.backend.exam.domain.QuizGenerator;
import com.uniflow.backend.exam.domain.QuizStatus;
import com.uniflow.backend.exam.domain.Question;
import com.uniflow.backend.exam.domain.QuestionType;
import com.uniflow.backend.exam.domain.ReviewCard;
import com.uniflow.backend.exam.domain.ReviewSourceType;
import com.uniflow.backend.exam.domain.Sm2Scheduler;
import com.uniflow.backend.exam.domain.StudyActivityType;
import com.uniflow.backend.exam.domain.StudySession;
import com.uniflow.backend.exam.domain.TfIdfIndex;
import com.uniflow.backend.exam.infrastructure.AnswerRepository;
import com.uniflow.backend.exam.infrastructure.ConceptMasteryRepository;
import com.uniflow.backend.exam.infrastructure.QuestionRepository;
import com.uniflow.backend.exam.infrastructure.QuizAttemptRepository;
import com.uniflow.backend.exam.infrastructure.QuizRepository;
import com.uniflow.backend.exam.infrastructure.ReviewCardRepository;
import com.uniflow.backend.exam.infrastructure.StudySessionRepository;
import com.uniflow.backend.resource.application.MaterialContentPort;
import com.uniflow.shared.dto.AnswerRequest;
import com.uniflow.shared.dto.AnswerResultResponse;
import com.uniflow.shared.dto.AttemptHistoryResponse;
import com.uniflow.shared.dto.AttemptResponse;
import com.uniflow.shared.dto.AttemptResultResponse;
import com.uniflow.shared.dto.QuizQuestionResponse;
import com.uniflow.shared.dto.QuizRequest;
import com.uniflow.shared.dto.QuizResponse;
import com.uniflow.shared.dto.WeakTopicResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class QuizService {

    private static final BigDecimal MINIMUM_RETRIEVAL_SCORE = new BigDecimal("0.05");

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final QuizAttemptRepository attemptRepository;
    private final AnswerRepository answerRepository;
    private final ConceptMasteryRepository masteryRepository;
    private final ReviewCardRepository reviewCardRepository;
    private final StudySessionRepository studySessionRepository;
    private final MaterialContentPort materialContentPort;
    private final AcademicCatalog academicCatalog;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public QuizService(
            QuizRepository quizRepository,
            QuestionRepository questionRepository,
            QuizAttemptRepository attemptRepository,
            AnswerRepository answerRepository,
            ConceptMasteryRepository masteryRepository,
            ReviewCardRepository reviewCardRepository,
            StudySessionRepository studySessionRepository,
            MaterialContentPort materialContentPort,
            AcademicCatalog academicCatalog,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
        this.masteryRepository = masteryRepository;
        this.reviewCardRepository = reviewCardRepository;
        this.studySessionRepository = studySessionRepository;
        this.materialContentPort = materialContentPort;
        this.academicCatalog = academicCatalog;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Transactional
    public QuizResponse generate(SecurityPrincipal principal, UUID versionId, QuizRequest request) {
        MaterialContentPort.MaterialInfo info = materialContentPort.findPublishedVersion(versionId)
                .orElseThrow(() -> ApiException.notFound("VERSION_NOT_FOUND", "Published material version not found"));
        requireManager(principal, info.moduleId());
        String title = request.title() == null ? "" : request.title().trim();
        if (title.isBlank() || title.length() > 200) {
            throw ApiException.badRequest("INVALID_QUIZ", "Quiz title must be 1 to 200 characters");
        }
        List<TfIdfIndex.Chunk> chunks = materialContentPort.findChunks(versionId).stream()
                .map(chunk -> new TfIdfIndex.Chunk(
                        versionId + "-" + chunk.ordinal(), chunk.pageNumber(), chunk.ordinal(), chunk.content()))
                .toList();
        List<QuizGenerator.Draft> drafts = new QuizGenerator().generate(chunks, request.questionCount());
        if (drafts.isEmpty()) {
            throw ApiException.badRequest("NO_QUESTION_SOURCE", "The material has too little text to generate questions");
        }
        Instant now = clock.instant();
        Quiz quiz = quizRepository.saveAndFlush(new Quiz(
                info.schoolId(), info.moduleId(), versionId, title, null, parseDifficulty(request.difficulty()),
                "AI", QuizStatus.PUBLISHED, principal.userId(), now));
        int position = 0;
        for (QuizGenerator.Draft draft : drafts) {
            materialContentPort.saveGeneratedQuestion(versionId, info.moduleId(), principal.userId(),
                    new MaterialContentPort.QuestionDraft(
                            draft.type().name(), draft.concept(), draft.prompt(), payload(draft),
                            draft.sourcePage(), "APPROVED"),
                    now);
            questionRepository.save(new Question(
                    quiz.getId(), draft.type(), draft.prompt(), toJson(draft.options()),
                    toJson(draft.correctAnswer()), draft.explanation(), draft.concept(), BigDecimal.ONE,
                    versionId, draft.sourcePage(), position++));
        }
        return toResponse(quiz, drafts.size());
    }

    @Transactional(readOnly = true)
    public List<QuizResponse> list(SecurityPrincipal principal, UUID moduleId) {
        requireModuleAccess(principal, moduleId);
        List<Quiz> quizzes = quizRepository.findAllByModuleIdAndStatusOrderByCreatedAtDesc(moduleId, QuizStatus.PUBLISHED);
        if (quizzes.isEmpty()) {
            return List.of();
        }
        Map<UUID, Integer> counts = questionRepository
                .findAllByQuizIdInOrderByPositionAsc(quizzes.stream().map(Quiz::getId).toList())
                .stream().collect(Collectors.groupingBy(Question::getQuizId, Collectors.summingInt(ignored -> 1)));
        return quizzes.stream().map(quiz -> toResponse(quiz, counts.getOrDefault(quiz.getId(), 0))).toList();
    }

    @Transactional
    public AttemptResponse startAttempt(SecurityPrincipal principal, UUID quizId) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> ApiException.notFound("QUIZ_NOT_FOUND", "Quiz not found"));
        if (quiz.getStatus() != QuizStatus.PUBLISHED) {
            throw ApiException.badRequest("QUIZ_NOT_AVAILABLE", "Only published quizzes can be attempted");
        }
        requireStudent(principal, quiz.getModuleId());
        QuizAttempt attempt = attemptRepository.saveAndFlush(new QuizAttempt(quizId, principal.userId(), clock.instant()));
        return new AttemptResponse(attempt.getId(), quizId, attempt.getStatus().name(), attempt.getStartedAt(),
                questionRepository.findAllByQuizIdOrderByPositionAsc(quizId).stream()
                        .map(this::toQuestionResponse)
                        .toList());
    }

    @Transactional
    public AttemptResultResponse submitAttempt(SecurityPrincipal principal, UUID attemptId,
                                               List<AnswerRequest> answers) {
        QuizAttempt attempt = attemptRepository.findByIdAndStudentIdForUpdate(attemptId, principal.userId())
                .orElseThrow(() -> ApiException.notFound("ATTEMPT_NOT_FOUND", "Attempt not found"));
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw ApiException.conflict("ATTEMPT_ALREADY_SUBMITTED", "This attempt has already been submitted");
        }
        Quiz quiz = quizRepository.findById(attempt.getQuizId())
                .orElseThrow(() -> ApiException.notFound("QUIZ_NOT_FOUND", "Quiz not found"));
        if (quiz.getStatus() != QuizStatus.PUBLISHED) {
            throw ApiException.badRequest("QUIZ_NOT_AVAILABLE", "Only published quizzes can be submitted");
        }
        requireStudent(principal, quiz.getModuleId());
        List<Question> questions = questionRepository.findAllByQuizIdOrderByPositionAsc(quiz.getId());
        Map<UUID, Question> byId = questions.stream()
                .collect(Collectors.toMap(Question::getId, question -> question));
        Map<UUID, String> responses = new HashMap<>();
        List<AnswerRequest> submittedAnswers = answers == null ? List.of() : answers;
        for (AnswerRequest answer : submittedAnswers) {
            if (answer.questionId() == null || !byId.containsKey(answer.questionId())) {
                throw ApiException.badRequest("INVALID_QUESTION", "Answer refers to a question outside this quiz");
            }
            if (responses.containsKey(answer.questionId())) {
                throw ApiException.badRequest("DUPLICATE_ANSWER", "Each question can be answered once");
            }
            responses.put(answer.questionId(), answer.response());
        }

        Instant now = clock.instant();
        BigDecimal score = BigDecimal.ZERO;
        BigDecimal maxScore = BigDecimal.ZERO;
        List<AnswerResultResponse> results = new ArrayList<>();
        List<Answer> answersToSave = new ArrayList<>();
        List<ConceptMastery> masteriesToSave = new ArrayList<>();
        List<ReviewCard> cardsToSave = new ArrayList<>();
        Map<String, ConceptMastery> masteryByConcept = masteryRepository
                .findAllByStudentIdAndModuleIdAndConceptIn(principal.userId(), quiz.getModuleId(),
                        questions.stream().map(Question::getConcept).distinct().toList())
                .stream().collect(Collectors.toMap(ConceptMastery::getConcept, mastery -> mastery, (a, b) -> a));
        Map<UUID, ReviewCard> cardByQuestion = reviewCardRepository
                .findAllByStudentIdAndSourceTypeAndSourceIdIn(principal.userId(), ReviewSourceType.QUESTION,
                        questions.stream().map(Question::getId).toList())
                .stream().collect(Collectors.toMap(ReviewCard::getSourceId, card -> card, (a, b) -> a));
        AnswerGrader grader = new AnswerGrader();
        Sm2Scheduler scheduler = new Sm2Scheduler();
        for (Question question : questions) {
            String expected = readString(question.getCorrectAnswer());
            String response = responses.get(question.getId());
            boolean correct = grader.isCorrect(question.getType(), expected, response);
            BigDecimal awarded = correct ? question.getPoints() : BigDecimal.ZERO;
            score = score.add(awarded);
            maxScore = maxScore.add(question.getPoints());
            answersToSave.add(new Answer(
                    attemptId, question.getId(), toJson(response), correct, awarded,
                    question.getExplanation(), now));
            ConceptMastery mastery = masteryByConcept.get(question.getConcept());
            if (mastery == null) {
                mastery = new ConceptMastery(principal.userId(), quiz.getModuleId(), question.getConcept());
                masteryByConcept.put(question.getConcept(), mastery);
            }
            mastery.recordResult(correct, now);
            masteriesToSave.add(mastery);

            ReviewCard card = cardByQuestion.get(question.getId());
            if (card == null) {
                card = new ReviewCard(principal.userId(), quiz.getModuleId(), ReviewSourceType.QUESTION,
                        question.getId(), question.getConcept(), now, now);
                cardByQuestion.put(question.getId(), card);
            }
            Sm2Scheduler.Result scheduled = scheduler.review(card.getEaseFactor(), card.getIntervalDays(),
                    card.getRepetitions(), card.getLapses(), correct ? 5 : 2, now);
            card.apply(scheduled.easeFactor(), scheduled.intervalDays(), scheduled.repetitions(),
                    scheduled.lapses(), scheduled.dueAt(), scheduled.lastReviewedAt());
            cardsToSave.add(card);
            results.add(new AnswerResultResponse(
                    question.getId(), correct, awarded, question.getExplanation(),
                    question.getSourcePage(), question.getConcept()));
        }
        answerRepository.saveAll(answersToSave);
        masteryRepository.saveAll(masteriesToSave);
        reviewCardRepository.saveAll(cardsToSave);
        attempt.submit(score, maxScore, now);
        attemptRepository.saveAndFlush(attempt);
        int minutes = (int) Math.max(1, Math.min(120, Duration.between(attempt.getStartedAt(), now).toMinutes()));
        studySessionRepository.save(new StudySession(
                principal.userId(), quiz.getModuleId(), StudyActivityType.QUIZ, quiz.getId(),
                attempt.getStartedAt(), now, minutes));
        return new AttemptResultResponse(
                attemptId, score.setScale(2, RoundingMode.HALF_UP),
                maxScore.setScale(2, RoundingMode.HALF_UP), results);
    }

    @Transactional(readOnly = true)
    public List<AttemptHistoryResponse> history(SecurityPrincipal principal, UUID moduleId) {
        requireStudent(principal, moduleId);
        List<QuizAttempt> attempts = attemptRepository.findAllByStudentIdOrderByStartedAtDesc(principal.userId());
        if (attempts.isEmpty()) {
            return List.of();
        }
        Map<UUID, Quiz> quizzes = quizRepository.findAllById(attempts.stream()
                        .map(QuizAttempt::getQuizId).distinct().toList())
                .stream().collect(Collectors.toMap(Quiz::getId, quiz -> quiz));
        return attempts.stream()
                .filter(attempt -> quizzes.containsKey(attempt.getQuizId()))
                .filter(attempt -> quizzes.get(attempt.getQuizId()).getModuleId().equals(moduleId))
                .map(attempt -> new AttemptHistoryResponse(
                        attempt.getId(), attempt.getQuizId(), quizzes.get(attempt.getQuizId()).getTitle(),
                        attempt.getStartedAt(), attempt.getSubmittedAt(), attempt.getScore(), attempt.getMaxScore()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<WeakTopicResponse> weakTopics(SecurityPrincipal principal, UUID moduleId) {
        requireStudent(principal, moduleId);
        return masteryRepository.findAllByStudentIdAndModuleIdOrderByMasteryAsc(principal.userId(), moduleId)
                .stream()
                .filter(mastery -> mastery.getMastery().compareTo(BigDecimal.valueOf(70)) < 0)
                .limit(5)
                .map(mastery -> new WeakTopicResponse(
                        mastery.getConcept(), mastery.getMastery(), mastery.getAttempts()))
                .toList();
    }

    private void requireManager(SecurityPrincipal principal, UUID moduleId) {
        ModuleInfo module = academicCatalog.findModule(principal.schoolId(), moduleId)
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found"));
        if (!module.schoolId().equals(principal.schoolId())
                || (!principal.hasRole("ADMIN")
                && !(principal.hasRole("TEACHER") && module.teacherId().equals(principal.userId())))) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot manage quizzes in this module");
        }
    }

    private void requireStudent(SecurityPrincipal principal, UUID moduleId) {
        ModuleInfo module = academicCatalog.findModule(principal.schoolId(), moduleId)
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found"));
        if (!module.schoolId().equals(principal.schoolId()) || !principal.hasRole("STUDENT")
                || !academicCatalog.isStudentEnrolled(moduleId, principal.userId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "You are not enrolled in this module");
        }
    }

    private void requireModuleAccess(SecurityPrincipal principal, UUID moduleId) {
        ModuleInfo module = academicCatalog.findModule(principal.schoolId(), moduleId)
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found"));
        if (!module.schoolId().equals(principal.schoolId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot access this module");
        }
        boolean manager = principal.hasRole("ADMIN")
                || (principal.hasRole("TEACHER") && module.teacherId().equals(principal.userId()));
        boolean enrolled = principal.hasRole("STUDENT")
                && academicCatalog.isStudentEnrolled(moduleId, principal.userId());
        if (!manager && !enrolled) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot access quizzes in this module");
        }
    }

    private QuizDifficulty parseDifficulty(String difficulty) {
        if (difficulty == null || difficulty.isBlank()) {
            return QuizDifficulty.MEDIUM;
        }
        try {
            return QuizDifficulty.valueOf(difficulty.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest("INVALID_DIFFICULTY", "Unknown quiz difficulty");
        }
    }

    private String payload(QuizGenerator.Draft draft) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("options", draft.options());
        payload.put("correctAnswer", draft.correctAnswer());
        payload.put("explanation", draft.explanation());
        payload.put("sourcePage", draft.sourcePage());
        return toJson(payload);
    }

    private QuizResponse toResponse(Quiz quiz, int questionCount) {
        return new QuizResponse(quiz.getId(), quiz.getModuleId(), quiz.getMaterialVersionId(), quiz.getTitle(),
                quiz.getDifficulty().name(), quiz.getStatus().name(), questionCount, quiz.getCreatedAt());
    }

    private QuizQuestionResponse toQuestionResponse(Question question) {
        List<String> options;
        try {
            options = question.getOptions() == null
                    ? List.of()
                    : objectMapper.readValue(question.getOptions(), new TypeReference<>() {
                    });
        } catch (JsonProcessingException exception) {
            options = List.of();
        }
        return new QuizQuestionResponse(question.getId(), question.getType().name(), question.getPrompt(),
                options, question.getPoints(), question.getSourcePage(), question.getConcept(), question.getPosition());
    }

    private String readString(String json) {
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, String.class);
        } catch (JsonProcessingException exception) {
            return json;
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw ApiException.internal("SERIALIZATION_FAILED", "Could not serialize exam data");
        }
    }
}
