package com.example.lab12;

import java.util.List;
import java.util.stream.IntStream;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.*;

class Lab12PdfRendererTest {
    private final Lab12PdfRenderer renderer = new Lab12PdfRenderer(
            new ClassPathResource("reports/fonts/DejaVuSans.ttf"), 2);

    private TaskPrintRow row(int id) {
        return new TaskPrintRow(id, "Cyrillic sample: \u0490 \u0404 \u0406 \u0407 " + id, "A & B <tag>",
                "Completed", true, "01.12.2026 12:00:00 +02:00", "-");
    }

    private ReportDocument report(List<TaskPrintRow> rows) {
        return new ReportDocument("Task Report", "03.12.2026 12:00:00 +02:00", "Europe/Kyiv", rows);
    }

    @Test
    void rendersCyrillicAndEscapesXml() throws Exception {
        var report = report(List.of(row(1)));
        assertTrue(renderer.html("task.ftl", report).contains("A &amp; B &lt;tag&gt;"));
        try (var pdf = Loader.loadPDF(renderer.render("task.ftl", report))) {
            String text = new PDFTextStripper().getText(pdf);
            assertTrue(text.contains("Cyrillic sample:"));
            assertTrue(text.contains("\u0490 \u0404 \u0406 \u0407"));
            assertTrue(text.contains("A & B <tag>"));
        }
    }

    @Test
    void rendersSeveralPagesWithRepeatedHeaderAndPageNumbers() throws Exception {
        var rows = IntStream.rangeClosed(1, 75).mapToObj(this::row).toList();
        try (var pdf = Loader.loadPDF(renderer.render("admin.ftl", report(rows)))) {
            assertTrue(pdf.getNumberOfPages() > 1);
            var stripper = new PDFTextStripper();
            stripper.setStartPage(2);
            stripper.setEndPage(2);
            String text = stripper.getText(pdf);
            assertTrue(text.contains("Title"));
            assertTrue(text.contains("Page 2"));
        }
    }

    @Test
    void templateAndRenderingErrorsAreNotPdfFiles() {
        var templateError = assertThrows(Lab12ReportException.class,
                () -> renderer.render("missing.ftl", report(List.of())));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, templateError.getStatus());
        var renderingError = assertThrows(Lab12ReportException.class,
                () -> renderer.renderHtml("<html><broken></html>"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, renderingError.getStatus());
    }

    @Test
    void missingFontPreventsStartup() {
        assertThrows(IllegalStateException.class, () -> new Lab12PdfRenderer(
                new ClassPathResource("reports/fonts/missing.ttf"), 2));
    }
}
