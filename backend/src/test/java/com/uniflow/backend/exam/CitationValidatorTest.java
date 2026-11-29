package com.uniflow.backend.exam;

import com.uniflow.backend.exam.domain.CitationValidator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CitationValidatorTest {

    private final CitationValidator validator = new CitationValidator();
    private final Map<Integer, String> pages = Map.of(
            1, "Multithreading executes threads concurrently.",
            2, "Database indexing accelerates queries.");

    @Test
    void acceptsRetrievedPageAndExactQuote() {
        CitationValidator.Result result = validator.validate(List.of(1, 2), pages,
                List.of(new CitationValidator.Citation(1, "Multithreading executes threads concurrently.")));

        assertThat(result.valid()).isTrue();
    }

    @Test
    void rejectsPageOutsideRetrievedSet() {
        CitationValidator.Result result = validator.validate(List.of(1), pages,
                List.of(new CitationValidator.Citation(2, "Database indexing accelerates queries.")));

        assertThat(result.valid()).isFalse();
        assertThat(result.reason()).contains("not retrieved");
    }

    @Test
    void rejectsFabricatedQuote() {
        CitationValidator.Result result = validator.validate(List.of(1), pages,
                List.of(new CitationValidator.Citation(1, "The exam is cancelled.")));

        assertThat(result.valid()).isFalse();
        assertThat(result.reason()).contains("not present");
    }

    @Test
    void rejectsAnswerWithoutCitations() {
        assertThat(validator.validate(List.of(1), pages, List.of()).valid()).isFalse();
    }
}
