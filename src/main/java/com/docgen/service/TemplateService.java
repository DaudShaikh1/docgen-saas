package com.docgen.service;

import com.docgen.domain.Template;
import com.docgen.domain.Tenant;
import com.docgen.dto.ValidationError;
import com.docgen.exception.TemplateValidationException;
import com.docgen.repository.TemplateRepository;
import com.docgen.service.validator.DocxTemplateValidator;
import com.docgen.service.validator.HtmlTemplateValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TemplateService {

    private final TemplateRepository templateRepository;
    private final StorageService storageService;
    private final HtmlTemplateValidator htmlValidator;
    private final DocxTemplateValidator docxValidator;

    @Value("${docgen.max-template-size-bytes}")
    private long maxSizeBytes;

    public Template ingest(Tenant tenant, MultipartFile file, String name, String samplePayload) {
        // 1. Size check (25MB limit)
        if (file.getSize() > maxSizeBytes) {
            throw new TemplateValidationException(List.of(
                    new ValidationError(0, 0,
                            "File size " + file.getSize() + " bytes exceeds maximum of " + maxSizeBytes + " bytes")
            ));
        }

        // 2. Determine engine type
        String filename = file.getOriginalFilename() != null
                ? file.getOriginalFilename().toLowerCase() : "";
        Template.EngineType engineType;
        if (filename.endsWith(".html") || filename.endsWith(".htm")) {
            engineType = Template.EngineType.HTML;
        } else if (filename.endsWith(".docx")) {
            engineType = Template.EngineType.DOCX;
        } else {
            throw new TemplateValidationException(List.of(
                    new ValidationError(0, 0, "Unsupported file type. Only .html and .docx are accepted.")
            ));
        }

        // 3. Read bytes and validate syntax
        byte[] fileBytes;
        try {
            fileBytes = file.getBytes();
        } catch (IOException e) {
            throw new RuntimeException("Failed to read uploaded file", e);
        }

        List<ValidationError> errors = engineType == Template.EngineType.HTML
                ? htmlValidator.validate(new String(fileBytes))
                : docxValidator.validate(fileBytes);

        if (!errors.isEmpty()) {
            throw new TemplateValidationException(errors);
        }

        // 4. Upload to S3
        String s3Key = "templates/" + tenant.getId() + "/" + UUID.randomUUID() + "/" + filename;
        storageService.upload(s3Key, fileBytes,
                engineType == Template.EngineType.HTML ? "text/html" : "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

        // 5. Persist metadata
        Template template = Template.builder()
                .tenant(tenant)
                .name(name)
                .engineType(engineType)
                .s3Key(s3Key)
                .samplePayload(samplePayload)
                .build();

        Template saved = templateRepository.save(template);
        log.info("Template ingested: id={}, engine={}, tenant={}", saved.getId(), engineType, tenant.getId());
        return saved;
    }

    public List<Template> listForTenant(Tenant tenant) {
        return templateRepository.findAllByTenant(tenant);
    }

    public void delete(UUID templateId, Tenant tenant) {
        Template t = templateRepository.findByIdAndTenant(templateId, tenant)
                .orElseThrow(() -> new RuntimeException("Template not found"));
        storageService.delete(t.getS3Key());
        templateRepository.delete(t);
    }
}
