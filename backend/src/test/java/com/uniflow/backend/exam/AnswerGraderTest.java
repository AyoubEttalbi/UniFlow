package com.uniflow.backend.exam;

import com.uniflow.backend.exam.domain.AnswerGrader;
import com.uniflow.backend.exam.domain.QuestionType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AnswerGraderTest {

    private final AnswerGrader grader = new AnswerGrader();

    @Test
    void gradesMcqAndShortAnswerCaseInsensitively() {
        assertThat(grader.isCorrect(QuestionType.MCQ, "Multithreading", " multithreading ")).isTrue();
        assertThat(grader.isCorrect(QuestionType.SHORT_ANSWER, "Deadlock", "dead lock")).isFalse();
    }

    @Test
    void gradesTrueFalse() {
        assertThat(grader.isCorrect(QuestionType.TRUE_FALSE, "true", "TRUE")).isTrue();
        assertThat(grader.isCorrect(QuestionType.TRUE_FALSE, "false", "true")).isFalse();
        assertThat(grader.isCorrect(QuestionType.TRUE_FALSE, "false", "wrong answer")).isFalse();
        assertThat(grader.isCorrect(QuestionType.TRUE_FALSE, "false", "no")).isTrue();
    }

    @Test
    void gradesExerciseByTermOverlap() {
        String reference = "Multithreading executes threads concurrently and can produce deadlocks.";
        assertThat(grader.isCorrect(QuestionType.EXERCISE, reference,
                "Threads run concurrently and may deadlock.")).isTrue();
        assertThat(grader.isCorrect(QuestionType.EXERCISE, reference, "Cooking pasta requires water.")).isFalse();
    }

    @Test
    void blankResponsesAreIncorrect() {
        assertThat(grader.isCorrect(QuestionType.MCQ, "Answer", "  ")).isFalse();
        assertThat(grader.isCorrect(QuestionType.SHORT_ANSWER, "Answer", null)).isFalse();
    }
}
