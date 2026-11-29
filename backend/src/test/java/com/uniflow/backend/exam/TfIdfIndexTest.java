package com.uniflow.backend.exam;

import com.uniflow.backend.exam.domain.TfIdfIndex;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TfIdfIndexTest {

    private final TfIdfIndex index = new TfIdfIndex();

    @Test
    void ranksRelevantChunkFirstAndExtractsKeywords() {
        List<TfIdfIndex.Chunk> chunks = List.of(
                new TfIdfIndex.Chunk("a", 1, 0, "Cooking recipes require fresh ingredients and careful timing."),
                new TfIdfIndex.Chunk("b", 2, 0, "Multithreading deadlocks happen when threads wait for locks."),
                new TfIdfIndex.Chunk("c", 3, 0, "Multithreading improves throughput but introduces race conditions."));

        List<TfIdfIndex.ScoredChunk> ranked = index.rank("multithreading deadlocks", chunks, 2);

        assertThat(ranked).hasSize(2);
        assertThat(ranked.get(0).chunk().pageNumber()).isEqualTo(2);
        assertThat(ranked.get(0).score()).isGreaterThan(0.0);
        assertThat(index.keywords(chunks, 6)).contains("multithreading");
    }

    @Test
    void emptyInputsReturnNoMatches() {
        assertThat(index.rank("", List.of(), 5)).isEmpty();
        assertThat(index.keywords(List.of(), 5)).isEmpty();
    }
}
