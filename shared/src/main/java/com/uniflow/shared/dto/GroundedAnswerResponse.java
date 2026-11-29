package com.uniflow.shared.dto;

import java.util.List;

public record GroundedAnswerResponse(
        String answer,
        List<Integer> citedPages,
        boolean supported
) {
    public GroundedAnswerResponse {
        citedPages = citedPages == null ? List.of() : List.copyOf(citedPages);
    }
}
