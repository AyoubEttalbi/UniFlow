package com.uniflow.backend.resource;

import com.uniflow.backend.resource.domain.MaterialChunker;
import com.uniflow.backend.resource.domain.PageText;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MaterialChunkerTest {

    private final MaterialChunker chunker = new MaterialChunker();

    @Test
    void keepsPageBoundariesProducesOverlapAndSequentialOrdinals() {
        String firstPage = ("Multithreading allows concurrent execution. ").repeat(40);
        String secondPage = "Database indexing accelerates queries. " .repeat(40);

        List<MaterialChunker.Chunk> chunks = chunker.chunk(List.of(
                new PageText(1, firstPage), new PageText(2, secondPage)));

        assertThat(chunks).hasSizeGreaterThan(2);
        assertThat(chunks).extracting(MaterialChunker.Chunk::ordinal)
                .containsExactly(0, 1, 2, 3);
        assertThat(chunks.stream().map(MaterialChunker.Chunk::pageNumber).distinct())
                .containsExactly(1, 2);
        assertThat(chunks.get(1).content()).contains("Multithreading");
        String firstChunk = chunks.get(0).content();
        assertThat(chunks.get(1).content())
                .contains(firstChunk.substring(firstChunk.length() - 80));
        assertThat(chunks.stream().filter(chunk -> chunk.pageNumber() == 1)
                .allMatch(chunk -> !chunk.content().contains("Database indexing"))).isTrue();
        assertThat(chunks.stream().filter(chunk -> chunk.pageNumber() == 2)
                .allMatch(chunk -> !chunk.content().contains("Multithreading"))).isTrue();
    }

    @Test
    void skipsBlankPages() {
        List<MaterialChunker.Chunk> chunks = chunker.chunk(List.of(
                new PageText(1, "   "), new PageText(2, "Short page.")));

        assertThat(chunks).hasSize(1);
        assertThat(chunks.get(0).pageNumber()).isEqualTo(2);
        assertThat(chunks.get(0).tokenCount()).isEqualTo(2);
    }
}
