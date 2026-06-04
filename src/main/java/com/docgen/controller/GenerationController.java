package com.docgen.controller;

import com.docgen.domain.Tenant;
import com.docgen.dto.GenerateRequest;
import com.docgen.repository.TemplateRepository;
import com.docgen.service.GenerationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/v1/templates")
@RequiredArgsConstructor
public class GenerationController {

    private final GenerationService generationService;
    private final TemplateRepository templateRepository;

    /**
     * POST /v1/templates/{templateId}/generate
     * Synchronously generate a PDF from a registered template + JSON payload.
     * Returns binary PDF with Content-Type: application/pdf.
     */
    @PostMapping("/{templateId}/generate")
    public ResponseEntity<byte[]> generate(
            @AuthenticationPrincipal Tenant tenant,
            @PathVariable UUID templateId,
            @Valid @RequestBody GenerateRequest request) throws Exception {

        var template = templateRepository.findByIdAndTenant(templateId, tenant)
                .orElseThrow(() -> new RuntimeException(
                        "Template not found or does not belong to tenant"));

        long start = System.currentTimeMillis();
        byte[] pdfBytes = generationService.generate(template, request.getPayload());
        long elapsed = System.currentTimeMillis() - start;

        log.info("Generated PDF: templateId={}, tenant={}, size={} bytes, elapsed={}ms",
                templateId, tenant.getId(), pdfBytes.length, elapsed);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"document.pdf\"")
                .header("X-Generation-Time-Ms", String.valueOf(elapsed))
                .body(pdfBytes);
    }
}
