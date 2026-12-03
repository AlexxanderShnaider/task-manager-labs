package com.example.lab12;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Lab12ReportService {
    private final Lab12ReportRepository repository;
    private final Lab12PdfRenderer renderer;
    private final ZoneId zone;
    private final int pdfLimit;
    private final int csvPageSize;
    private final DateTimeFormatter formatter;

    public Lab12ReportService(Lab12ReportRepository repository, Lab12PdfRenderer renderer,
            @Value("${app.lab12.zone:Europe/Kyiv}") String zone,
            @Value("${app.lab12.pdf-limit:200}") int pdfLimit,
            @Value("${app.lab12.csv-page-size:250}") int csvPageSize) {
        if (pdfLimit < 1 || pdfLimit > 10000 || csvPageSize < 1 || csvPageSize > 10000) {
            throw new IllegalArgumentException("Report limits must be between 1 and 10000");
        }
        this.repository = repository;
        this.renderer = renderer;
        this.zone = ZoneId.of(zone);
        this.pdfLimit = pdfLimit;
        this.csvPageSize = csvPageSize;
        this.formatter = DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm:ss XXX").withZone(this.zone);
    }

    private String format(Instant instant) {
        return instant == null ? "-" : formatter.format(instant);
    }

    private TaskPrintRow row(Lab12ReportRepository.TaskData task, boolean compact) {
        String description = task.description() == null ? "" : task.description();
        if (compact && description.codePointCount(0, description.length()) > 160) {
            description = description.substring(0, description.offsetByCodePoints(0, 160)) + "...";
        }
        return new TaskPrintRow(task.id(), task.title(), description,
                task.completed() ? "Completed" : "Pending", task.completed(),
                format(task.createdAt()), format(task.updatedAt()));
    }

    private ReportDocument document(String title, List<TaskPrintRow> rows, Instant now) {
        return new ReportDocument(title, format(now), zone.getId(), rows);
    }

    private Lab12ReportException notFound(long id) {
        return new Lab12ReportException(HttpStatus.NOT_FOUND, "Task not found: " + id);
    }

    public byte[] taskPdf(long id) {
        var task = repository.find(id).orElseThrow(() -> notFound(id));
        return renderer.render("task.ftl", document("Task Details", List.of(row(task, false)), Instant.now()));
    }

    public byte[] adminPdf() {
        var tasks = repository.limited(pdfLimit + 1);
        if (tasks.size() > pdfLimit) {
            throw new Lab12ReportException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "PDF report exceeds the configured limit of " + pdfLimit + " tasks; use CSV export");
        }
        return renderer.render("admin.ftl", document("Task Report",
                tasks.stream().map(task -> row(task, true)).toList(), Instant.now()));
    }

    public record SavedPdf(byte[] bytes, boolean reused) {}

    @Transactional
    public SavedPdf confirmation(long id) {
        var task = repository.lock(id).orElseThrow(() -> notFound(id));
        var existing = repository.saved(id);
        if (existing.isPresent()) {
            return new SavedPdf(existing.get(), true);
        }
        Instant now = Instant.now();
        byte[] pdf = renderer.render("confirmation.ftl",
                document("Task Registration Confirmation", List.of(row(task, false)), now));
        repository.save(id, pdf, now);
        return new SavedPdf(pdf, false);
    }

    public long csvLastId() {
        return repository.lastId();
    }

    public void writeCsv(OutputStream output, long lastId) throws IOException {
        var writer = new OutputStreamWriter(output, StandardCharsets.UTF_8);
        writer.write('\uFEFF');
        writer.write("id,title,description,status,created_at,updated_at\r\n");
        long after = 0;
        while (after < lastId) {
            var tasks = repository.nextPage(after, lastId, csvPageSize);
            if (tasks.isEmpty()) {
                break;
            }
            for (var task : tasks) {
                TaskPrintRow row = row(task, false);
                writer.write(row.getId() + "," + csvCell(row.getTitle()) + "," + csvCell(row.getDescription())
                        + "," + csvCell(row.getStatus()) + "," + csvCell(row.getCreatedAt())
                        + "," + csvCell(row.getUpdatedAt()) + "\r\n");
                after = row.getId();
            }
            writer.flush();
        }
        writer.flush();
    }

    static String csvCell(String value) {
        String trimmed = value.stripLeading();
        if (!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0
                || value.startsWith("\t") || value.startsWith("\r") || value.startsWith("\n")) {
            value = "'" + value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
