package com.example.lab12;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class Lab12ReportControllerTest {
    private final Lab12ReportService service = mock(Lab12ReportService.class);
    private final org.springframework.test.web.servlet.MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new Lab12ReportController(service)).build();

    @Test
    void sendsPdfAttachment() throws Exception {
        when(service.taskPdf(1)).thenReturn(new byte[]{1, 2, 3});
        mvc.perform(get("/api/reports/tasks/1/pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"task-1.pdf\""))
                .andExpect(content().bytes(new byte[]{1, 2, 3}));
    }

    @Test
    void sendsProblemInsteadOfPartialFile() throws Exception {
        when(service.adminPdf()).thenThrow(new Lab12ReportException(
                HttpStatus.UNPROCESSABLE_ENTITY, "PDF limit exceeded"));
        mvc.perform(get("/api/admin/reports/tasks/pdf"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().contentType("application/problem+json"))
                .andExpect(header().doesNotExist("Content-Disposition"))
                .andExpect(jsonPath("$.detail").value("PDF limit exceeded"));
    }

    @Test
    void exposesConfirmationReuse() throws Exception {
        when(service.confirmation(1)).thenReturn(new Lab12ReportService.SavedPdf(new byte[]{1}, true));
        mvc.perform(post("/api/reports/tasks/1/confirmation"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Report-Status", "REUSED"));
    }
}
