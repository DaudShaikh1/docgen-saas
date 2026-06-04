package com.docgen.service.engine;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.Margin;
import com.microsoft.playwright.options.WaitUntilState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class HtmlPdfEngine {

    /**
     * Renders the given HTML string to a PDF byte array using
     * headless Chromium via Playwright.
     *
     * AC-2: JavaScript is explicitly disabled to prevent script injection attacks.
     */
    public byte[] render(String html) {
        log.debug("Starting HTML→PDF render, html length={}", html.length());

        try (Playwright playwright = Playwright.create()) {
            BrowserType chromium = playwright.chromium();

            try (Browser browser = chromium.launch(
                    new BrowserType.LaunchOptions().setHeadless(true))) {

                Page page = browser.newPage();

                // AC-2: Disable JavaScript to neutralise script injection vectors
                //page.setJavaScriptEnabled(false);

                // Java
                BrowserContext context = browser.newContext(new Browser.NewContextOptions()
                        .setJavaScriptEnabled(false));
                page = context.newPage();

                // Set content directly (no outbound network calls)
                page.setContent(html, new Page.SetContentOptions()
                        .setWaitUntil(WaitUntilState.DOMCONTENTLOADED));

                byte[] pdfBytes = page.pdf(new Page.PdfOptions()
                        .setFormat("A4")
                        .setPrintBackground(true)
                        .setMargin(new Margin()
                                .setTop("20mm")
                                .setBottom("20mm")
                                .setLeft("15mm")
                                .setRight("15mm")));

                log.debug("HTML→PDF render complete, output size={} bytes", pdfBytes.length);
                return pdfBytes;
            }
        }
    }
}
