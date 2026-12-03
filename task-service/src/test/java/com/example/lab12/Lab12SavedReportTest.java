package com.example.lab12;

import liquibase.integration.spring.SpringLiquibase;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@Testcontainers(disabledWithoutDocker = true)
class Lab12SavedReportTest {
    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Test
    void persistedConfirmationSurvivesNewServiceAndRendererInstances() throws Exception {
        var datasource = new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        var liquibase = new SpringLiquibase();
        liquibase.setDataSource(datasource);
        liquibase.setChangeLog("classpath:db/changelog/db.changelog-master.yaml");
        liquibase.afterPropertiesSet();
        var jdbc = new JdbcTemplate(datasource);
        Long id = jdbc.queryForObject("insert into tasks (title, description, completed) values ('Task', 'Description', false) returning id", Long.class);
        var transaction = new TransactionTemplate(new DataSourceTransactionManager(datasource));
        byte[] original = {10, 20, 30};
        var firstRenderer = mock(Lab12PdfRenderer.class);
        when(firstRenderer.render(eq("confirmation.ftl"), any())).thenReturn(original);
        var first = new Lab12ReportService(new Lab12ReportRepository(jdbc), firstRenderer, "Europe/Kyiv", 2, 1);
        var generated = transaction.execute(status -> first.confirmation(id));
        assertNotNull(generated);
        assertFalse(generated.reused());
        jdbc.update("update tasks set title = 'Updated' where id = ?", id);
        var nextRenderer = mock(Lab12PdfRenderer.class);
        var next = new Lab12ReportService(new Lab12ReportRepository(new JdbcTemplate(datasource)),
                nextRenderer, "Europe/Kyiv", 2, 1);
        var reused = transaction.execute(status -> next.confirmation(id));
        assertNotNull(reused);
        assertTrue(reused.reused());
        assertArrayEquals(original, reused.bytes());
        assertEquals(1L, jdbc.queryForObject("select count(*) from lab12_saved_reports where task_id = ?", Long.class, id).longValue());
        verifyNoInteractions(nextRenderer);
    }
}
