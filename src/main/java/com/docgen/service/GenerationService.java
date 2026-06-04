package com.docgen.service;

import com.docgen.domain.Template;
import com.docgen.service.engine.DocxPdfEngine;
import com.docgen.service.engine.HtmlPdfEngine;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.jknack.handlebars.Handlebars;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class GenerationService {

    private final HtmlPdfEngine htmlPdfEngine;
    private final DocxPdfEngine docxPdfEngine;
    private final StorageService storageService;
    private final ObjectMapper objectMapper;

    @SuppressWarnings("unchecked")
    public byte[] generate(Template template, String jsonPayload) throws Exception {
        log.info("Generating document: templateId={}, engine={}", template.getId(), template.getEngineType());

        // Fetch raw template from S3 (or cache - TODO: add Redis cache layer)
        byte[] rawTemplate = storageService.download(template.getS3Key());

        // Parse the data payload
        Map<String, Object> data = objectMapper.readValue(jsonPayload, Map.class);

        return switch (template.getEngineType()) {
            case HTML  -> generateHtmlPdf(rawTemplate, data);
            case DOCX  -> generateDocxPdf(rawTemplate, data);
        };
    }

    private byte[] generateHtmlPdf(byte[] rawTemplate, Map<String, Object> data) throws Exception {
        String htmlTemplate = new String(rawTemplate);
        Handlebars handlebars = new Handlebars();
        String rendered = handlebars.compileInline(htmlTemplate).apply(data);
        return htmlPdfEngine.render(rendered);
    }

    private byte[] generateDocxPdf(byte[] rawTemplate, Map<String, Object> data) throws Exception {
        byte[] mergedDocx = mergeDocxTemplate(rawTemplate, data);
        return docxPdfEngine.convert(mergedDocx);
    }

    /**
     * Replaces {{placeholder}} tokens in all DOCX runs (paragraphs + table cells).
     */
    private byte[] mergeDocxTemplate(byte[] templateBytes, Map<String, Object> data) throws Exception {
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(templateBytes));
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            // Replace in body paragraphs
            for (XWPFParagraph para : doc.getParagraphs()) {
                replaceInParagraph(para, data);
            }

            // Replace in table cells
            for (XWPFTable table : doc.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        for (XWPFParagraph para : cell.getParagraphs()) {
                            replaceInParagraph(para, data);
                        }
                    }
                }
            }

            // Replace in headers/footers
            for (XWPFHeader header : doc.getHeaderList()) {
                for (XWPFParagraph para : header.getParagraphs()) {
                    replaceInParagraph(para, data);
                }
            }
            for (XWPFFooter footer : doc.getFooterList()) {
                for (XWPFParagraph para : footer.getParagraphs()) {
                    replaceInParagraph(para, data);
                }
            }

            doc.write(out);
            return out.toByteArray();
        }
    }

    private void replaceInParagraph(XWPFParagraph para, Map<String, Object> data) {
        for (XWPFRun run : para.getRuns()) {
            String text = run.getText(0);
            if (text == null) continue;
            for (Map.Entry<String, Object> entry : data.entrySet()) {
                text = text.replace("{{" + entry.getKey() + "}}",
                        entry.getValue() != null ? String.valueOf(entry.getValue()) : "");
            }
            run.setText(text, 0);
        }
    }
}
