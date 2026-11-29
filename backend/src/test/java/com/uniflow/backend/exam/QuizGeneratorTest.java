package com.uniflow.backend.exam;

import com.uniflow.backend.exam.domain.QuestionType;
import com.uniflow.backend.exam.domain.QuizGenerator;
import com.uniflow.backend.exam.domain.TfIdfIndex;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class QuizGeneratorTest {

    @Test
    void generatesPageGroundedQuestionsOfEveryType() {
        List<TfIdfIndex.Chunk> chunks = List.of(
                new TfIdfIndex.Chunk("a", 1, 0, "Multithreading executes threads concurrently. Deadlocks block threads permanently."),
                new TfIdfIndex.Chunk("b", 2, 0, "Database indexing accelerates queries. Indexing consumes additional storage."));

        List<QuizGenerator.Draft> drafts = new QuizGenerator().generate(chunks, 8);

        assertThat(drafts).hasSize(8);
        assertThat(drafts).extracting(QuizGenerator.Draft::type)
                .containsExactly(QuestionType.MCQ, QuestionType.TRUE_FALSE, QuestionType.SHORT_ANSWER,
                        QuestionType.EXERCISE, QuestionType.MCQ, QuestionType.TRUE_FALSE,
                        QuestionType.SHORT_ANSWER, QuestionType.EXERCISE);
        assertThat(drafts).allSatisfy(draft -> assertThat(draft.sourcePage()).isPositive());
        assertThat(drafts).allSatisfy(draft -> assertThat(draft.correctAnswer()).isNotBlank());
        assertThat(drafts.get(0).options()).contains(drafts.get(0).correctAnswer());
        assertThat(drafts.get(2).prompt()).contains("____");
    }

    @Test
    void refusesToGenerateWithoutEnoughKeywords() {
        assertThat(new QuizGenerator().generate(List.of(), 4)).isEmpty();
        assertThat(new QuizGenerator().generate(
                List.of(new TfIdfIndex.Chunk("a", 1, 0, "a b c")), 4)).isEmpty();
    }
}
