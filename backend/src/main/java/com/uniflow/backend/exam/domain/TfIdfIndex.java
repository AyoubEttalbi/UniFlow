package com.uniflow.backend.exam.domain;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public final class TfIdfIndex {

    private static final Pattern TOKEN = Pattern.compile("[\\p{L}\\p{N}]+");
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "with", "that", "this", "from", "are", "was", "were", "has", "have",
            "les", "des", "une", "dans", "pour", "est", "sont", "avec", "sur", "par", "plus", "aux");

    public List<ScoredChunk> rank(String query, List<Chunk> chunks, int topK) {
        if (query == null || query.isBlank() || chunks == null || chunks.isEmpty() || topK <= 0) {
            return List.of();
        }
        List<Map<String, Integer>> frequencies = new ArrayList<>();
        Map<String, Integer> documentFrequency = new HashMap<>();
        for (Chunk chunk : chunks) {
            Map<String, Integer> frequency = tokenFrequency(chunk.content());
            frequencies.add(frequency);
            for (String term : frequency.keySet()) {
                documentFrequency.merge(term, 1, Integer::sum);
            }
        }
        Map<String, Double> idf = new HashMap<>();
        for (Map.Entry<String, Integer> entry : documentFrequency.entrySet()) {
            idf.put(entry.getKey(), Math.log((1.0 + chunks.size()) / (1.0 + entry.getValue())) + 1.0);
        }
        List<String> queryTerms = tokens(query).stream().distinct().toList();
        List<ScoredChunk> scored = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            Map<String, Integer> frequency = frequencies.get(i);
            double dot = 0.0;
            double queryNorm = 0.0;
            double documentNorm = 0.0;
            for (Map.Entry<String, Integer> entry : frequency.entrySet()) {
                double weight = entry.getValue() * idf.getOrDefault(entry.getKey(), 1.0);
                documentNorm += weight * weight;
            }
            for (String term : queryTerms) {
                double queryWeight = idf.getOrDefault(term, 1.0);
                queryNorm += queryWeight * queryWeight;
                Integer raw = frequency.get(term);
                if (raw != null) {
                    dot += queryWeight * raw * idf.getOrDefault(term, 1.0);
                }
            }
            if (dot > 0.0 && queryNorm > 0.0 && documentNorm > 0.0) {
                double score = dot / (Math.sqrt(queryNorm) * Math.sqrt(documentNorm));
                scored.add(new ScoredChunk(chunks.get(i), round(score)));
            }
        }
        scored.sort(Comparator.comparingDouble(ScoredChunk::score).reversed()
                .thenComparing(result -> result.chunk().pageNumber())
                .thenComparingInt(result -> result.chunk().ordinal()));
        return List.copyOf(scored.subList(0, Math.min(topK, scored.size())));
    }

    public List<String> keywords(List<Chunk> chunks, int limit) {
        if (chunks == null || chunks.isEmpty() || limit <= 0) {
            return List.of();
        }
        Map<String, Integer> documentFrequency = new HashMap<>();
        Map<String, Integer> totalFrequency = new HashMap<>();
        for (Chunk chunk : chunks) {
            Map<String, Integer> frequency = tokenFrequency(chunk.content());
            for (Map.Entry<String, Integer> entry : frequency.entrySet()) {
                documentFrequency.merge(entry.getKey(), 1, Integer::sum);
                totalFrequency.merge(entry.getKey(), entry.getValue(), Integer::sum);
            }
        }
        Map<String, Double> scores = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : totalFrequency.entrySet()) {
            String term = entry.getKey();
            if (term.length() < 4 || STOP_WORDS.contains(term)) {
                continue;
            }
            double idf = Math.log((1.0 + chunks.size()) / (1.0 + documentFrequency.get(term))) + 1.0;
            scores.put(term, entry.getValue() * idf);
        }
        return scores.entrySet().stream()
                .sorted(Comparator.comparingDouble(Map.Entry<String, Double>::getValue).reversed()
                        .thenComparing(Map.Entry::getKey))
                .limit(limit)
                .map(Map.Entry::getKey)
                .toList();
    }

    private Map<String, Integer> tokenFrequency(String content) {
        Map<String, Integer> frequency = new LinkedHashMap<>();
        for (String token : tokens(content == null ? "" : content)) {
            frequency.merge(token, 1, Integer::sum);
        }
        return frequency;
    }

    private List<String> tokens(String content) {
        List<String> result = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(content.toLowerCase(Locale.ROOT));
        while (matcher.find()) {
            String token = matcher.group();
            if (token.length() >= 2 && !STOP_WORDS.contains(token)) {
                result.add(token);
            }
        }
        return result;
    }

    private double round(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }

    public record Chunk(String id, int pageNumber, int ordinal, String content) {
    }

    public record ScoredChunk(Chunk chunk, double score) {
    }
}
