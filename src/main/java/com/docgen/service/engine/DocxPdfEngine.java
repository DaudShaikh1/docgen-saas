package com.docgen.service.engine;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.*;
import java.util.Comparator;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class DocxPdfEngine {

    @Value("${docgen.generation-timeout-seconds:30}")
    private int timeoutSeconds;

    /**
     * Converts a DOCX byte array to PDF using LibreOffice CLI.
     * LibreOffice must be installed locally: sudo apt install libreoffice
     */
    public byte[] convert(byte[] docxBytes) throws Exception {
        Path tmpDir = Files.createTempDirectory("docgen-" + UUID.randomUUID());
        log.debug("DOCX→PDF conversion started in tmpDir={}", tmpDir);

        try {
            Path docxFile = tmpDir.resolve("input.docx");
            Files.write(docxFile, docxBytes);

            ProcessBuilder pb = new ProcessBuilder(
                    "libreoffice",
                    "--headless",
                    "--convert-to", "pdf",
                    "--outdir", tmpDir.toString(),
                    docxFile.toString()
            );
            pb.redirectErrorStream(true);
            pb.environment().put("HOME", tmpDir.toString()); // isolate LO user profile

            Process process = pb.start();
            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);

            if (!finished) {
                process.destroyForcibly();
                throw new RuntimeException(
                        "LibreOffice conversion timed out after " + timeoutSeconds + "s");
            }

            int exitCode = process.exitValue();
            if (exitCode != 0) {
                String output = new String(process.getInputStream().readAllBytes());
                throw new RuntimeException("LibreOffice exited with code " + exitCode + ": " + output);
            }

            Path pdfPath = tmpDir.resolve("input.pdf");
            if (!Files.exists(pdfPath)) {
                throw new RuntimeException("LibreOffice did not produce output PDF");
            }

            byte[] pdfBytes = Files.readAllBytes(pdfPath);
            log.debug("DOCX→PDF complete, output size={} bytes", pdfBytes.length);
            return pdfBytes;

        } finally {
            // Always clean up temp files
            Files.walk(tmpDir)
                    .sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(File::delete);
        }
    }
}
