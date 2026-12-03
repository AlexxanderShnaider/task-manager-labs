package com.example.lab12;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
public class Lab12ReportController {
    private static final Logger log = LoggerFactory.getLogger(Lab12ReportController.class);
    private final Lab12ReportService reports;

    public Lab12ReportController(Lab12ReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/api/reports/tasks/{id}/pdf")
    public ResponseEntity<byte[]> task(@PathVariable("id") long id) {
        return pdf("task-" + id + ".pdf", reports.taskPdf(id), null);
    }

    @GetMapping("/api/admin/reports/tasks/pdf")
    public ResponseEntity<byte[]> admin() {
        return pdf("tasks-report.pdf", reports.adminPdf(), null);
    }

    @PostMapping("/api/reports/tasks/{id}/confirmation")
    public ResponseEntity<byte[]> confirmation(@PathVariable("id") long id) {
        var result = reports.confirmation(id);
        return pdf("task-" + id + "-confirmation.pdf", result.bytes(), result.reused() ? "REUSED" : "GENERATED");
    }

    @GetMapping("/api/admin/reports/tasks/csv")
    public ResponseEntity<StreamingResponseBody> csv() {
        long lastId = reports.csvLastId();
        StreamingResponseBody body = output -> reports.writeCsv(output, lastId);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment("tasks.csv"))
                .body(body);
    }

    private ResponseEntity<byte[]> pdf(String name, byte[] bytes, String state) {
        var response = ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_PDF).contentLength(bytes.length)
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment(name));
        if (state != null) {
            response.header("X-Report-Status", state);
        }
        return response.body(bytes);
    }

    private String attachment(String name) {
        return ContentDisposition.attachment().filename(name).build().toString();
    }

    @ExceptionHandler(Lab12ReportException.class)
    public ResponseEntity<ProblemDetail> failure(Lab12ReportException ex) {
        if (ex.getStatus().is5xxServerError()) {
            log.error("Report generation failed", ex);
        }
        return ResponseEntity.status(ex.getStatus()).contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(ProblemDetail.forStatusAndDetail(ex.getStatus(), ex.getMessage()));
    }
}
