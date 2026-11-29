package com.uniflow.backend.exam.domain;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class AnswerGrader {

    public boolean isCorrect(QuestionType type, String expected, String response) {
        if (expected == null || response == null) {
            return false;
        }
        String actual = normalize(response);
        if (actual.isEmpty()) {
            return false;
        }
        String answer = normalize(expected);
        return switch (type) {
            case MCQ, SHORT_ANSWER -> actual.equals(answer);
            case TRUE_FALSE -> {
                Boolean expectedBool = parseBoolean(answer);
                Boolean actualBool = parseBoolean(actual);
                yield expectedBool != null && expectedBool.equals(actualBool);
            }
            case EXERCISE -> overlap(answer, actual) >= 0.25;
        };
    }

    private Boolean parseBoolean(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "true", "1", "yes" -> true;
            case "false", "0", "no" -> false;
            default -> null;
        };
    }

    private String normalize(String value) {
        return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private double overlap(String expected, String actual) {
        Set<String> left = tokens(expected);
        Set<String> right = tokens(actual);
        if (left.isEmpty() || right.isEmpty()) {
            return 0.0;
        }
        Set<String> intersection = new HashSet<>(left);
        intersection.retainAll(right);
        Set<String> union = new HashSet<>(left);
        union.addAll(right);
        return (double) intersection.size() / union.size();
    }

    private Set<String> tokens(String value) {
        return Arrays.stream(value.split("[^\\p{L}\\p{N}]+"))
                .filter(token -> token.length() > 3)
                .collect(HashSet::new, HashSet::add, HashSet::addAll);
    }
}
