package com.uniflow.backend.exam.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class QuizGenerator {

    private final TfIdfIndex index = new TfIdfIndex();

    public List<Draft> generate(List<TfIdfIndex.Chunk> chunks, int count) {
        if (chunks == null || chunks.isEmpty() || count <= 0) {
            return List.of();
        }
        List<String> keywords = index.keywords(chunks, 12);
        if (keywords.size() < 4) {
            return List.of();
        }
        List<Draft> drafts = new ArrayList<>();
        QuestionType[] types = QuestionType.values();
        for (int i = 0; i < count; i++) {
            TfIdfIndex.Chunk chunk = chunks.get(i % chunks.size());
            String keyword = keywordFor(chunk, keywords, i);
            String alternate = keywords.get((i + 3) % keywords.size());
            if (alternate.equals(keyword)) {
                alternate = keywords.get((keywords.size() - 1 - (i % keywords.size())));
            }
            String sentence = sentenceFor(chunk.content(), keyword);
            QuestionType type = types[i % types.length];
            drafts.add(switch (type) {
                case MCQ -> new Draft(type, concept(keyword),
                        "Which term completes this course sentence? " + blank(sentence, keyword),
                        List.of(keyword, alternate, keywords.get((i + 5) % keywords.size()),
                                keywords.get((i + 7) % keywords.size())).stream().distinct().limit(4).toList(),
                        keyword, sentence, chunk.pageNumber());
                case TRUE_FALSE -> {
                    boolean truth = (i / types.length) % 2 == 0;
                    String statement = truth ? sentence : sentence.replaceAll("(?i)" + keyword, alternate);
                    yield new Draft(type, concept(keyword), "True or false? " + statement,
                            List.of(), Boolean.toString(truth), sentence, chunk.pageNumber());
                }
                case SHORT_ANSWER -> new Draft(type, concept(keyword),
                        "According to the material, which term fills the blank? " + blank(sentence, keyword),
                        List.of(), keyword, sentence, chunk.pageNumber());
                case EXERCISE -> new Draft(type, concept(keyword),
                        "Using page " + chunk.pageNumber() + ", explain the role of " + keyword + ".",
                        List.of(), sentence, sentence, chunk.pageNumber());
            });
        }
        return List.copyOf(drafts);
    }

    private String keywordFor(TfIdfIndex.Chunk chunk, List<String> keywords, int index) {
        String content = chunk.content() == null ? "" : chunk.content().toLowerCase(Locale.ROOT);
        for (int offset = 0; offset < keywords.size(); offset++) {
            String candidate = keywords.get((index + offset) % keywords.size());
            if (content.contains(candidate)) {
                return candidate;
            }
        }
        return keywords.get(index % keywords.size());
    }

    private String sentenceFor(String content, String keyword) {
        String text = content == null ? "" : content.replaceAll("\\s+", " ").trim();
        String[] sentences = text.split("(?<=[.!?])\\s+");
        for (String sentence : sentences) {
            if (sentence.toLowerCase(Locale.ROOT).contains(keyword.toLowerCase(Locale.ROOT))) {
                return trim(sentence);
            }
        }
        return trim(sentences.length == 0 ? keyword : sentences[0]);
    }

    private String blank(String sentence, String keyword) {
        return sentence.replaceAll("(?i)" + keyword, "____");
    }

    private String trim(String value) {
        String result = value.trim();
        return result.length() > 280 ? result.substring(0, 277) + "..." : result;
    }

    private String concept(String keyword) {
        return keyword.length() > 120 ? keyword.substring(0, 120) : keyword;
    }

    public record Draft(
            QuestionType type,
            String concept,
            String prompt,
            List<String> options,
            String correctAnswer,
            String explanation,
            int sourcePage
    ) {
        public Draft {
            options = options == null ? List.of() : List.copyOf(options);
        }
    }
}
