package com.docgen.service.validator;

import com.docgen.dto.ValidationError;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class DocxTemplateValidator {

    private static final Pattern OPEN_TAG  = Pattern.compile("\\{\\{#(\\w+)");
    private static final Pattern CLOSE_TAG = Pattern.compile("\\{\\{/(\\w+)");

    public List<ValidationError> validate(byte[] docxBytes) {
        List<ValidationError> errors = new ArrayList<>();

        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(docxBytes))) {
            int paraIndex = 0;
            for (XWPFParagraph para : doc.getParagraphs()) {
                String text = para.getText();
                errors.addAll(checkParagraph(text, paraIndex));
                paraIndex++;
            }
            // Validate tables too
            for (XWPFTable table : doc.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        for (XWPFParagraph para : cell.getParagraphs()) {
                            String text = para.getText();
                            errors.addAll(checkParagraph(text, paraIndex));
                            paraIndex++;
                        }
                    }
                }
            }
        } catch (Exception e) {
            errors.add(new ValidationError(0, 0, "Cannot parse DOCX file: " + e.getMessage()));
        }

        return errors;
    }

    private List<ValidationError> checkParagraph(String text, int lineNum) {
        List<ValidationError> errors = new ArrayList<>();
        if (text == null || text.isBlank()) return errors;

        List<String> opens  = extract(OPEN_TAG,  text);
        List<String> closes = extract(CLOSE_TAG, text);

        for (String tag : opens) {
            if (!closes.contains(tag)) {
                errors.add(new ValidationError(
                        lineNum, 0,
                        "Unclosed block tag {{#" + tag + "}} in paragraph: \"" + snippet(text) + "\""
                ));
            }
        }
        return errors;
    }

    private List<String> extract(Pattern p, String input) {
        List<String> list = new ArrayList<>();
        Matcher m = p.matcher(input);
        while (m.find()) list.add(m.group(1));
        return list;
    }

    private String snippet(String text) {
        return text.length() > 60 ? text.substring(0, 60) + "..." : text;
    }
}
