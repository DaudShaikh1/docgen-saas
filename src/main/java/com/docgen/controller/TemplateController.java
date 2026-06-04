package com.docgen.controller;

import com.docgen.domain.Template;
import com.docgen.domain.Tenant;
import com.docgen.service.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/v1/templates")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;

    /**
     * POST /v1/templates
     * Upload and register a new template (.html or .docx).
     */
    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<?> upload(
            @AuthenticationPrincipal Tenant tenant,
            @RequestParam("file") MultipartFile file,
            @RequestParam("name") String name,
            @RequestParam(value = "samplePayload", defaultValue = "{}") String samplePayload) {

        Template saved = templateService.ingest(tenant, file, name, samplePayload);

        return ResponseEntity.ok(Map.of(
                "templateId",   saved.getId(),
                "name",         saved.getName(),
                "engineType",   saved.getEngineType(),
                "createdAt",    saved.getCreatedAt()
        ));
    }

    /**
     * GET /v1/templates
     * List all templates for the authenticated tenant.
     */
    @GetMapping
    public ResponseEntity<?> list(@AuthenticationPrincipal Tenant tenant) {
        List<Map<String, Object>> result = templateService.listForTenant(tenant).stream()
                .map(t -> Map.<String, Object>of(
                        "templateId",  t.getId(),
                        "name",        t.getName(),
                        "engineType",  t.getEngineType(),
                        "createdAt",   t.getCreatedAt()
                ))
                .collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    /**
     * DELETE /v1/templates/{templateId}
     */
    @DeleteMapping("/{templateId}")
    public ResponseEntity<?> delete(
            @AuthenticationPrincipal Tenant tenant,
            @PathVariable UUID templateId) {

        templateService.delete(templateId, tenant);
        return ResponseEntity.ok(Map.of("message", "Template deleted successfully"));
    }
}
