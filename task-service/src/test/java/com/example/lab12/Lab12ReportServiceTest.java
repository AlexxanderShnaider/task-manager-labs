package com.example.lab12;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class Lab12ReportServiceTest {
    private final Lab12ReportRepository repository = mock(Lab12ReportRepository.class);
    private final Lab12PdfRenderer renderer = mock(Lab12PdfRenderer.class);
    private final Lab12ReportService service = new Lab12ReportService(repository, renderer, "Europe/Kyiv", 2, 1);

    private Lab12ReportRepository.TaskData task(long id, String title) {
        return new Lab12ReportRepository.TaskData(id, title, "Description, \"text\"", true,
                Instant.parse("2026-12-01T10:00:00Z"), null);
    }

    @Test
    void preparesPrintDtoAndCalculatesDatesAndTotalsInJava() {
        when(repository.find(1)).thenReturn(Optional.of(task(1, "Title")));
        when(renderer.render(eq("task.ftl"), any())).thenReturn(new byte[]{1});
        service.taskPdf(1);
        var captor = ArgumentCaptor.forClass(ReportDocument.class);
        verify(renderer).render(eq("task.ftl"), captor.capture());
        var dto = captor.getValue();
        assertEquals(1, dto.getTotal());
        assertEquals(1, dto.getCompleted());
        assertEquals(0, dto.getPending());
        assertEquals("01.12.2026 12:00:00 +02:00", dto.getRows().get(0).getCreatedAt());
    }

    @Test
    void rejectsAdminPdfAboveConfiguredLimitBeforeRendering() {
        when(repository.limited(3)).thenReturn(List.of(task(1, "A"), task(2, "B"), task(3, "C")));
        var error = assertThrows(Lab12ReportException.class, service::adminPdf);
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, error.getStatus());
        verifyNoInteractions(renderer);
    }

    @Test
    void missingTaskReturnsNotFound() {
        when(repository.find(9)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(Lab12ReportException.class,
                () -> service.taskPdf(9)).getStatus());
    }

    @Test
    void repeatedConfirmationReturnsStoredBytesWithoutRenderingAgain() {
        byte[] original = {1, 2, 3};
        when(repository.lock(1)).thenReturn(Optional.of(task(1, "A")));
        when(repository.saved(1)).thenReturn(Optional.empty(), Optional.of(original));
        when(renderer.render(eq("confirmation.ftl"), any())).thenReturn(original);
        assertFalse(service.confirmation(1).reused());
        var second = service.confirmation(1);
        assertTrue(second.reused());
        assertArrayEquals(original, second.bytes());
        verify(renderer, times(1)).render(eq("confirmation.ftl"), any());
        verify(repository, times(1)).save(eq(1L), eq(original), any());
    }

    @Test
    void failedConfirmationDoesNotSaveDocument() {
        when(repository.lock(1)).thenReturn(Optional.of(task(1, "A")));
        when(repository.saved(1)).thenReturn(Optional.empty());
        when(renderer.render(eq("confirmation.ftl"), any())).thenThrow(
                new Lab12ReportException(HttpStatus.INTERNAL_SERVER_ERROR, "Rendering failed"));
        assertThrows(Lab12ReportException.class, () -> service.confirmation(1));
        verify(repository, never()).save(anyLong(), any(), any());
    }

    @Test
    void streamsCsvInPagesAndEscapesSpreadsheetCells() throws Exception {
        when(repository.nextPage(0, 2, 1)).thenReturn(List.of(task(1, "=1+1")));
        when(repository.nextPage(1, 2, 1)).thenReturn(List.of(task(2, "Title")));
        var output = new ByteArrayOutputStream();
        service.writeCsv(output, 2);
        String csv = output.toString(StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("\uFEFFid,title,description,status"));
        assertTrue(csv.contains("\"'=1+1\""));
        assertTrue(csv.contains("\"Description, \"\"text\"\"\""));
        assertTrue(csv.contains("Title"));
        verify(repository).nextPage(0, 2, 1);
        verify(repository).nextPage(1, 2, 1);
        verifyNoInteractions(renderer);
    }
}
