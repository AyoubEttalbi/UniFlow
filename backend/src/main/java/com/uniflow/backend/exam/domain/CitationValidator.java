package com.uniflow.backend.exam.domain;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public final class CitationValidator {

    public Result validate(List<Integer> availablePages, Map<Integer, String> pageTexts,
                           List<Citation> citations) {
        if (citations == null || citations.isEmpty()) {
            return new Result(false, "A factual answer must include at least one citation");
        }
        for (Citation citation : citations) {
            if (!availablePages.contains(citation.page())) {
                return new Result(false, "Cited page " + citation.page() + " was not retrieved");
            }
            String quote = normalize(citation.quote());
            String pageText = normalize(pageTexts.getOrDefault(citation.page(), ""));
            if (quote.isEmpty() || pageText.isEmpty() || !pageText.contains(quote)) {
                return new Result(false, "Quoted span is not present on cited page " + citation.page());
            }
        }
        return new Result(true, "All citations are grounded in the retrieved material");
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    public record Citation(int page, String quote) {
    }

    public record Result(boolean valid, String reason) {
    }
}
