package com.uniflow.backend.resource.domain;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public final class MaterialChunker {

    private static final int TARGET_CHARS = 1000;
    private static final int OVERLAP_CHARS = 150;

    public List<Chunk> chunk(List<PageText> pages) {
        List<Chunk> result = new ArrayList<>();
        int ordinal = 0;
        for (PageText page : pages) {
            String text = page.text() == null ? "" : page.text().replaceAll("\\s+", " ").trim();
            if (text.isEmpty()) {
                continue;
            }
            int start = 0;
            while (start < text.length()) {
                int end = Math.min(start + TARGET_CHARS, text.length());
                if (end < text.length()) {
                    int breakPoint = text.lastIndexOf(' ', end);
                    if (breakPoint > start + TARGET_CHARS / 2) {
                        end = breakPoint;
                    }
                }
                String content = text.substring(start, end).trim();
                if (!content.isEmpty()) {
                    result.add(new Chunk(page.pageNumber(), ordinal++, content, tokenCount(content)));
                }
                if (end >= text.length()) {
                    break;
                }
                int next = end - OVERLAP_CHARS;
                start = Math.max(start + 1, next);
            }
        }
        return List.copyOf(result);
    }

    private int tokenCount(String content) {
        return content.split("\\s+").length;
    }

    public record Chunk(int pageNumber, int ordinal, String content, int tokenCount) {
    }
}
