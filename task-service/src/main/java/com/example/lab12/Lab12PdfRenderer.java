package com.example.lab12;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import freemarker.core.XMLOutputFormat;
import freemarker.template.Configuration;
import freemarker.template.TemplateExceptionHandler;
import java.awt.Font;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.StringWriter;
import java.util.Map;
import java.util.concurrent.Semaphore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class Lab12PdfRenderer {
    private final Configuration templates;
    private final byte[] font;
    private final Semaphore slots;

    public Lab12PdfRenderer(
            @Value("${app.lab12.font:classpath:reports/fonts/DejaVuSans.ttf}") Resource resource,
            @Value("${app.lab12.pdf-concurrency:2}") int concurrency) {
        if (concurrency < 1) {
            throw new IllegalArgumentException("PDF concurrency must be positive");
        }
        slots = new Semaphore(concurrency);
        try (var input = resource.getInputStream()) {
            font = input.readAllBytes();
            Font parsed = Font.createFont(Font.TRUETYPE_FONT, new ByteArrayInputStream(font));
            if (parsed.canDisplayUpTo("\u0490 \u0404 \u0406 \u0407 \u0491 \u0454 \u0456 \u0457") != -1) {
                throw new IllegalStateException("Font does not support Ukrainian text");
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Lab12 PDF font is missing, invalid or lacks Cyrillic: " + resource, ex);
        }
        templates = new Configuration(Configuration.VERSION_2_3_34);
        templates.setClassForTemplateLoading(Lab12PdfRenderer.class, "/reports/templates");
        templates.setDefaultEncoding("UTF-8");
        templates.setOutputFormat(XMLOutputFormat.INSTANCE);
        templates.setAutoEscapingPolicy(Configuration.ENABLE_IF_SUPPORTED_AUTO_ESCAPING_POLICY);
        templates.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        templates.setLogTemplateExceptions(false);
        templates.setWrapUncheckedExceptions(true);
    }

    public String html(String template, ReportDocument document) {
        try (StringWriter out = new StringWriter()) {
            templates.getTemplate(template).process(Map.of("report", document), out);
            return out.toString();
        } catch (Exception ex) {
            throw new Lab12ReportException(HttpStatus.INTERNAL_SERVER_ERROR, "Report template generation failed", ex);
        }
    }

    public byte[] render(String template, ReportDocument document) {
        if (!slots.tryAcquire()) {
            throw new Lab12ReportException(HttpStatus.SERVICE_UNAVAILABLE, "PDF generator is busy; try again later");
        }
        try {
            return renderHtml(html(template, document));
        } finally {
            slots.release();
        }
    }

    byte[] renderHtml(String html) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.withHtmlContent(html, null);
            builder.useUriResolver((base, uri) -> null);
            builder.useFont(() -> new ByteArrayInputStream(font), "DejaVu Sans");
            builder.toStream(out);
            builder.run();
            byte[] bytes = out.toByteArray();
            try (var pdf = org.apache.pdfbox.Loader.loadPDF(bytes)) {
                if (pdf.getNumberOfPages() == 0) {
                    throw new IllegalStateException("Generated PDF has no pages");
                }
            }
            return bytes;
        } catch (Exception ex) {
            throw new Lab12ReportException(HttpStatus.INTERNAL_SERVER_ERROR, "PDF rendering failed", ex);
        }
    }
}
