package com.uniflow.backend.resource.api;

import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.resource.application.MaterialService;
import com.uniflow.shared.dto.MaterialResponse;
import com.uniflow.shared.dto.MaterialVersionResponse;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class MaterialController {

    private final MaterialService materialService;

    public MaterialController(MaterialService materialService) {
        this.materialService = materialService;
    }

    @PostMapping(path = "/modules/{moduleId}/materials", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public MaterialResponse upload(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID moduleId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "visibility", required = false) String visibility
    ) {
        return materialService.upload(principal, moduleId, file, title, type, visibility);
    }

    @GetMapping("/modules/{moduleId}/materials")
    public List<MaterialResponse> list(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID moduleId
    ) {
        return materialService.list(principal, moduleId);
    }

    @PostMapping("/materials/{materialId}/publish")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public MaterialResponse publish(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID materialId
    ) {
        return materialService.publish(principal, materialId);
    }

    @GetMapping("/materials/{materialId}/versions")
    public List<MaterialVersionResponse> versions(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID materialId
    ) {
        return materialService.versions(principal, materialId);
    }

    @GetMapping("/material-versions/{versionId}/download")
    public ResponseEntity<byte[]> download(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID versionId
    ) {
        MaterialService.DownloadedMaterial downloaded = materialService.download(principal, versionId);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(downloaded.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(downloaded.contentType()))
                .contentLength(downloaded.content().length)
                .body(downloaded.content());
    }
}
