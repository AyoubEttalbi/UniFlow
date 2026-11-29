package com.uniflow.backend.exam.application;

import com.uniflow.backend.academic.application.AcademicCatalog;
import com.uniflow.backend.academic.application.ModuleInfo;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.exam.domain.CitationValidator;
import com.uniflow.backend.exam.domain.TfIdfIndex;
import com.uniflow.backend.resource.application.MaterialContentPort;
import com.uniflow.shared.dto.GroundedAnswerRequest;
import com.uniflow.shared.dto.GroundedAnswerResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import java.util.Map;

@Service
public class CourseAssistantService {

    private static final double MINIMUM_SCORE = 0.05;
    private static final int TOP_K = 8;
    private static final int ANSWER_SNIPPETS = 3;
    private static final int SNIPPET_CHARS = 260;
    private static final String NOT_COVERED = "The material does not cover this.";

    private final MaterialContentPort materialContentPort;
    private final AcademicCatalog academicCatalog;
    private final TfIdfIndex index;
    private final CitationValidator citationValidator;

    public CourseAssistantService(MaterialContentPort materialContentPort,
                                  AcademicCatalog academicCatalog,
                                  TfIdfIndex index,
                                  CitationValidator citationValidator) {
        this.materialContentPort = materialContentPort;
        this.academicCatalog = academicCatalog;
        this.index = index;
        this.citationValidator = citationValidator;
    }

    @Transactional(readOnly = true)
    public GroundedAnswerResponse ask(SecurityPrincipal principal, UUID versionId, GroundedAnswerRequest request) {
        MaterialContentPort.MaterialInfo info = materialContentPort.findPublishedVersion(versionId)
                .orElseThrow(() -> ApiException.notFound("VERSION_NOT_FOUND", "Published material version not found"));
        requireReadable(principal, info);
        List<TfIdfIndex.Chunk> chunks = materialContentPort.findChunks(versionId).stream()
                .map(chunk -> new TfIdfIndex.Chunk(
                        versionId + "-" + chunk.ordinal(), chunk.pageNumber(), chunk.ordinal(), chunk.content()))
                .toList();
        List<TfIdfIndex.ScoredChunk> ranked = index.rank(request.question(), chunks, TOP_K).stream()
                .filter(result -> result.score() >= MINIMUM_SCORE)
                .toList();
        if (ranked.isEmpty()) {
            return new GroundedAnswerResponse(NOT_COVERED, List.of(), false);
        }

        Map<Integer, String> pageTexts = new LinkedHashMap<>();
        List<CitationValidator.Citation> citations = new ArrayList<>();
        List<String> snippets = new ArrayList<>();
        for (TfIdfIndex.ScoredChunk result : ranked) {
            int page = result.chunk().pageNumber();
            pageTexts.merge(page, result.chunk().content(), (first, second) -> first + " " + second);
        }
        for (TfIdfIndex.ScoredChunk result : ranked.subList(0, Math.min(ANSWER_SNIPPETS, ranked.size()))) {
            String snippet = snippet(result.chunk().content());
            int page = result.chunk().pageNumber();
            snippets.add(snippet + " (p." + page + ")");
            citations.add(new CitationValidator.Citation(page, snippet));
        }
        CitationValidator.Result validation = citationValidator.validate(
                List.copyOf(pageTexts.keySet()), pageTexts, citations);
        if (!validation.valid()) {
            return new GroundedAnswerResponse(NOT_COVERED, List.of(), false);
        }
        List<Integer> citedPages = citations.stream().map(CitationValidator.Citation::page).distinct().toList();
        return new GroundedAnswerResponse(String.join(" ", snippets), citedPages, true);
    }

    private void requireReadable(SecurityPrincipal principal, MaterialContentPort.MaterialInfo info) {
        ModuleInfo module = academicCatalog.findModule(principal.schoolId(), info.moduleId())
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found"));
        if (!module.schoolId().equals(principal.schoolId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot access this material");
        }
        boolean manager = principal.hasRole("ADMIN")
                || (principal.hasRole("TEACHER") && module.teacherId().equals(principal.userId()));
        if (manager) {
            return;
        }
        boolean enrolled = principal.hasRole("STUDENT")
                && academicCatalog.isStudentEnrolled(info.moduleId(), principal.userId());
        boolean visible = "PRIVATE".equals(info.visibility())
                ? info.uploadedBy().equals(principal.userId())
                : true;
        if (!enrolled || !visible) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot access this material");
        }
    }

    private String snippet(String content) {
        String text = content == null ? "" : content.replaceAll("\\s+", " ").trim();
        if (text.length() <= SNIPPET_CHARS) {
            return text;
        }
        int end = text.lastIndexOf(' ', SNIPPET_CHARS);
        return text.substring(0, end > SNIPPET_CHARS / 2 ? end : SNIPPET_CHARS);
    }
}
