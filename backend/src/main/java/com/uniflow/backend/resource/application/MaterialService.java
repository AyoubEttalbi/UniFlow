package com.uniflow.backend.resource.application;

import com.uniflow.backend.academic.application.AcademicCatalog;
import com.uniflow.backend.academic.application.ModuleInfo;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.event.MaterialPublishedEvent;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.common.storage.StoredFile;
import com.uniflow.backend.common.storage.StorageService;
import com.uniflow.backend.resource.domain.GeneratedQuestion;
import com.uniflow.backend.resource.domain.Material;
import com.uniflow.backend.resource.domain.MaterialChunk;
import com.uniflow.backend.resource.domain.MaterialChunker;
import com.uniflow.backend.resource.domain.MaterialStatus;
import com.uniflow.backend.resource.domain.MaterialType;
import com.uniflow.backend.resource.domain.MaterialVersion;
import com.uniflow.backend.resource.domain.MaterialVisibility;
import com.uniflow.backend.resource.domain.PageText;
import com.uniflow.backend.resource.infrastructure.GeneratedQuestionRepository;
import com.uniflow.backend.resource.infrastructure.MaterialChunkRepository;
import com.uniflow.backend.resource.infrastructure.MaterialRepository;
import com.uniflow.backend.resource.infrastructure.MaterialVersionRepository;
import com.uniflow.shared.dto.MaterialResponse;
import com.uniflow.shared.dto.MaterialVersionResponse;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class MaterialService implements MaterialContentPort {

    private static final long MAX_FILE_BYTES = 20L * 1024 * 1024;

    private final MaterialRepository materialRepository;
    private final MaterialVersionRepository versionRepository;
    private final MaterialChunkRepository chunkRepository;
    private final GeneratedQuestionRepository generatedQuestionRepository;
    private final AcademicCatalog academicCatalog;
    private final StorageService storageService;
    private final PdfTextExtractor pdfTextExtractor;
    private final MaterialChunker chunker;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public MaterialService(
            MaterialRepository materialRepository,
            MaterialVersionRepository versionRepository,
            MaterialChunkRepository chunkRepository,
            GeneratedQuestionRepository generatedQuestionRepository,
            AcademicCatalog academicCatalog,
            StorageService storageService,
            PdfTextExtractor pdfTextExtractor,
            MaterialChunker chunker,
            ApplicationEventPublisher eventPublisher,
            Clock clock
    ) {
        this.materialRepository = materialRepository;
        this.versionRepository = versionRepository;
        this.chunkRepository = chunkRepository;
        this.generatedQuestionRepository = generatedQuestionRepository;
        this.academicCatalog = academicCatalog;
        this.storageService = storageService;
        this.pdfTextExtractor = pdfTextExtractor;
        this.chunker = chunker;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public MaterialResponse upload(SecurityPrincipal principal, UUID moduleId, MultipartFile file,
                                   String title, String type, String visibility) {
        var module = requireManager(principal, moduleId);
        byte[] content = validatePdf(file);
        String displayTitle = title == null || title.isBlank() ? file.getOriginalFilename() : title.trim();
        if (displayTitle == null || displayTitle.isBlank() || displayTitle.length() > 200) {
            throw ApiException.badRequest("INVALID_MATERIAL", "Title must be 1 to 200 characters");
        }
        MaterialType materialType = parseType(type);
        MaterialVisibility materialVisibility = parseVisibility(visibility);
        Instant now = clock.instant();

        List<PageText> pages;
        try {
            pages = pdfTextExtractor.extract(content);
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest("INVALID_PDF", exception.getMessage());
        }
        List<MaterialChunker.Chunk> chunks = chunker.chunk(pages);
        if (chunks.isEmpty()) {
            throw ApiException.badRequest("PDF_NO_TEXT", "The PDF contains no extractable text");
        }

        StoredFile stored;
        try {
            stored = storageService.store("materials", content);
        } catch (RuntimeException exception) {
            throw ApiException.internal("STORAGE_FAILED", "Could not store the uploaded file");
        }
        scheduleCleanupOnFailure(stored.storageKey());

        Material material = materialRepository.saveAndFlush(new Material(
                module.schoolId(), moduleId, null, displayTitle, null, materialType, materialVisibility,
                MaterialStatus.PUBLISHED, principal.userId(), now));
        MaterialVersion version = versionRepository.saveAndFlush(new MaterialVersion(
                material.getId(), 1, safeFileName(file.getOriginalFilename()), stored.storageKey(),
                "application/pdf", stored.sizeBytes(), stored.checksumSha256(), pages.size(), null,
                principal.userId(), now));
        material.addVersion(1);
        materialRepository.saveAndFlush(material);
        for (MaterialChunker.Chunk chunk : chunks) {
            chunkRepository.save(new MaterialChunk(
                    version.getId(), chunk.pageNumber(), chunk.ordinal(), chunk.content(),
                    chunk.tokenCount(), now));
        }

        List<UUID> studentIds = notificationRecipients(moduleId, materialVisibility);
        if (!studentIds.isEmpty()) {
            eventPublisher.publishEvent(new MaterialPublishedEvent(
                    module.schoolId(), moduleId, material.getId(), displayTitle, studentIds, now));
        }
        return toResponse(material);
    }

    @Transactional(readOnly = true)
    public List<MaterialResponse> list(SecurityPrincipal principal, UUID moduleId) {
        var module = academicCatalog.findModule(principal.schoolId(), moduleId)
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found"));
        boolean manager = canManage(principal, module);
        if (!manager && !(principal.hasRole("STUDENT") && academicCatalog.isStudentEnrolled(moduleId, principal.userId()))) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot access materials in this module");
        }
        return materialRepository.findAllByModuleIdOrderByCreatedAtDesc(moduleId).stream()
                .filter(material -> manager || canViewStudent(material, principal.userId()))
                .filter(material -> material.getStatus() == MaterialStatus.PUBLISHED)
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MaterialVersionResponse> versions(SecurityPrincipal principal, UUID materialId) {
        Material material = requireReadableMaterial(principal, materialId);
        return versionRepository.findAllByMaterialIdOrderByVersionNoDesc(material.getId()).stream()
                .map(this::toVersionResponse)
                .toList();
    }

    @Transactional
    public MaterialResponse publish(SecurityPrincipal principal, UUID materialId) {
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> ApiException.notFound("MATERIAL_NOT_FOUND", "Material not found"));
        requireManager(principal, material.getModuleId());
        if (material.getStatus() == MaterialStatus.PUBLISHED) {
            return toResponse(material);
        }
        Instant now = clock.instant();
        material.publish(principal.userId(), now);
        materialRepository.saveAndFlush(material);
        List<UUID> studentIds = notificationRecipients(material.getModuleId(), material.getVisibility());
        if (!studentIds.isEmpty()) {
            eventPublisher.publishEvent(new MaterialPublishedEvent(
                    material.getSchoolId(), material.getModuleId(), material.getId(),
                    material.getTitle(), studentIds, now));
        }
        return toResponse(material);
    }

    @Transactional(readOnly = true)
    public DownloadedMaterial download(SecurityPrincipal principal, UUID versionId) {
        MaterialVersion version = versionRepository.findById(versionId)
                .orElseThrow(() -> ApiException.notFound("VERSION_NOT_FOUND", "Material version not found"));
        requireReadableMaterial(principal, version.getMaterialId());
        byte[] content;
        try {
            content = storageService.load(version.getStorageKey());
        } catch (RuntimeException exception) {
            throw ApiException.notFound("FILE_NOT_FOUND", "Stored file not found");
        }
        return new DownloadedMaterial(version.getFileName(), version.getContentType(), content);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MaterialInfo> findPublishedVersion(UUID versionId) {
        return versionRepository.findById(versionId).map(version -> {
            Material material = materialRepository.findById(version.getMaterialId()).orElse(null);
            if (material == null || material.getStatus() != MaterialStatus.PUBLISHED) {
                return null;
            }
            return new MaterialInfo(version.getId(), version.getMaterialId(), material.getModuleId(),
                    material.getSchoolId(), material.getTitle(), material.getVisibility().name(),
                    material.getUploadedBy());
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChunkInfo> findChunks(UUID versionId) {
        return chunkRepository.findAllByMaterialVersionIdOrderByOrdinalAsc(versionId).stream()
                .map(chunk -> new ChunkInfo(chunk.getMaterialVersionId(), chunk.getPageNumber(),
                        chunk.getOrdinal(), chunk.getContent(), chunk.getTokenCount()))
                .toList();
    }

    @Override
    @Transactional
    public void saveGeneratedQuestion(UUID versionId, UUID moduleId, UUID reviewerId,
                                      MaterialContentPort.QuestionDraft draft, Instant now) {
        generatedQuestionRepository.save(new GeneratedQuestion(
                versionId, moduleId, draft.concept(), draft.type(), draft.prompt(), draft.payload(),
                draft.sourcePage(), draft.status(), reviewerId, now));
    }

    private List<UUID> notificationRecipients(UUID moduleId, MaterialVisibility visibility) {
        if (visibility == MaterialVisibility.PRIVATE) {
            return List.of();
        }
        return List.copyOf(academicCatalog.findActiveStudentIds(moduleId));
    }

    private ModuleInfo requireManager(SecurityPrincipal principal, UUID moduleId) {
        var module = academicCatalog.findModule(principal.schoolId(), moduleId)
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found"));
        if (!canManage(principal, module)) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot manage materials in this module");
        }
        return module;
    }

    private boolean canManage(SecurityPrincipal principal, ModuleInfo module) {
        if (!module.schoolId().equals(principal.schoolId())) {
            return false;
        }
        return principal.hasRole("ADMIN")
                || (principal.hasRole("TEACHER") && module.teacherId().equals(principal.userId()));
    }

    private Material requireReadableMaterial(SecurityPrincipal principal, UUID materialId) {
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> ApiException.notFound("MATERIAL_NOT_FOUND", "Material not found"));
        var module = academicCatalog.findModule(principal.schoolId(), material.getModuleId())
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found"));
        if (!module.schoolId().equals(principal.schoolId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot access this material");
        }
        if (canManage(principal, module)) {
            return material;
        }
        if (material.getStatus() != MaterialStatus.PUBLISHED) {
            throw ApiException.notFound("MATERIAL_NOT_FOUND", "Material not found");
        }
        if (!principal.hasRole("STUDENT") || !academicCatalog.isStudentEnrolled(module.id(), principal.userId())
                || !canViewStudent(material, principal.userId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot access this material");
        }
        return material;
    }

    private boolean canViewStudent(Material material, UUID studentId) {
        return switch (material.getVisibility()) {
            case OFFICIAL, SHARED -> true;
            case PRIVATE -> material.getUploadedBy().equals(studentId);
        };
    }

    private byte[] validatePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("INVALID_FILE", "A PDF file is required");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw ApiException.badRequest("FILE_TOO_LARGE", "The file exceeds the 20 MB limit");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().split(";")[0].trim();
        if (!"application/pdf".equalsIgnoreCase(contentType)) {
            throw ApiException.badRequest("INVALID_FILE_TYPE", "Only PDF files are accepted");
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException exception) {
            throw ApiException.badRequest("INVALID_FILE", "Could not read the uploaded file");
        }
        if (content.length < 5 || content[0] != '%' || content[1] != 'P' || content[2] != 'D'
                || content[3] != 'F' || content[4] != '-') {
            throw ApiException.badRequest("INVALID_FILE_TYPE", "The file is not a PDF");
        }
        return content;
    }

    private void scheduleCleanupOnFailure(String storageKey) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != TransactionSynchronization.STATUS_COMMITTED) {
                    storageService.delete(storageKey);
                }
            }
        });
    }

    private MaterialType parseType(String type) {
        if (type == null || type.isBlank()) {
            return MaterialType.COURSE_PDF;
        }
        try {
            return MaterialType.valueOf(type.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest("INVALID_MATERIAL_TYPE", "Unknown material type");
        }
    }

    private MaterialVisibility parseVisibility(String visibility) {
        if (visibility == null || visibility.isBlank()) {
            return MaterialVisibility.OFFICIAL;
        }
        try {
            return MaterialVisibility.valueOf(visibility.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest("INVALID_VISIBILITY", "Unknown visibility value");
        }
    }

    private String safeFileName(String name) {
        if (name == null || name.isBlank()) {
            return "material.pdf";
        }
        return name.replaceAll("[\\r\\n]", " ").trim();
    }

    private MaterialResponse toResponse(Material material) {
        return new MaterialResponse(
                material.getId(), material.getModuleId(), material.getActivityId(), material.getTitle(),
                material.getType().name(), material.getVisibility().name(), material.getStatus().name(),
                material.getCurrentVersionNo(), material.getCreatedAt());
    }

    private MaterialVersionResponse toVersionResponse(MaterialVersion version) {
        return new MaterialVersionResponse(
                version.getId(), version.getMaterialId(), version.getVersionNo(), version.getFileName(),
                version.getContentType(), version.getSizeBytes(), version.getPageCount(), version.getCreatedAt());
    }

    public record DownloadedMaterial(String fileName, String contentType, byte[] content) {
    }
}
