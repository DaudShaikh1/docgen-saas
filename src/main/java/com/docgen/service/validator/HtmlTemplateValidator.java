package com.docgen.service.validator;

import com.docgen.dto.ValidationError;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class HtmlTemplateValidator {

    // Detect unclosed Handlebars block helpers: {{#each}} without {{/each}}, etc.
    private static final Pattern OPEN_BLOCK  = Pattern.compile("\\{\\{#(\\w+)");
    private static final Pattern CLOSE_BLOCK = Pattern.compile("\\{\\{/(\\w+)");

    public List<ValidationError> validate(String html) {
        List<ValidationError> errors = new ArrayList<>();

        // 1. Check for unclosed block helpers
        List<String> opens  = extractAll(OPEN_BLOCK,  html);
        List<String> closes = extractAll(CLOSE_BLOCK, html);

        for (String tag : opens) {
            if (!closes.contains(tag)) {
                int offset = html.indexOf("{{#" + tag);
                errors.add(new ValidationError(
                        lineOf(html, offset),
                        offset,
                        "Unclosed block helper: {{#" + tag + "}} has no matching {{/" + tag + "}}"
                ));
            }
        }

        // 2. Malformed tags: single brace or odd brace counts
        Matcher m = Pattern.compile("(?<!\\{)\\{(?!\\{)|(?<!\\})\\}(?!\\})").matcher(html);
        while (m.find()) {
            errors.add(new ValidationError(
                    lineOf(html, m.start()),
                    m.start(),
                    "Malformed template syntax near: '" + context(html, m.start()) + "'"
            ));
        }

        return errors;
    }

    private List<String> extractAll(Pattern pattern, String input) {
        List<String> results = new ArrayList<>();
        Matcher m = pattern.matcher(input);
        while (m.find()) results.add(m.group(1));
        return results;
    }

    private int lineOf(String text, int offset) {
        return (int) text.substring(0, Math.min(offset, text.length()))
                .chars().filter(c -> c == '\n').count() + 1;
    }

    private String context(String text, int offset) {
        int start = Math.max(0, offset - 10);
        int end   = Math.min(text.length(), offset + 10);
        return text.substring(start, end).replace("\n", "\\n");
    }
}
