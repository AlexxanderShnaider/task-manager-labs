package com.example.lab12;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class Lab12ReportRepository {
    private static final String SELECT = "select id, title, description, completed, created_at, updated_at from tasks";
    private final JdbcTemplate jdbc;

    public Lab12ReportRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record TaskData(long id, String title, String description, boolean completed,
                           Instant createdAt, Instant updatedAt) {}

    private TaskData map(ResultSet rs, int row) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        return new TaskData(rs.getLong("id"), rs.getString("title"), rs.getString("description"),
                rs.getBoolean("completed"), created == null ? null : created.toInstant(),
                updated == null ? null : updated.toInstant());
    }

    public Optional<TaskData> find(long id) {
        return jdbc.query(SELECT + " where id = ?", this::map, id).stream().findFirst();
    }

    public Optional<TaskData> lock(long id) {
        return jdbc.query(SELECT + " where id = ? for update", this::map, id).stream().findFirst();
    }

    public List<TaskData> limited(int limit) {
        return jdbc.query(SELECT + " order by id limit ?", this::map, limit);
    }

    public long lastId() {
        Long id = jdbc.queryForObject("select coalesce(max(id), 0) from tasks", Long.class);
        return id == null ? 0 : id;
    }

    public List<TaskData> nextPage(long after, long last, int size) {
        return jdbc.query(SELECT + " where id > ? and id <= ? order by id limit ?",
                this::map, after, last, size);
    }

    public Optional<byte[]> saved(long taskId) {
        return jdbc.query("select pdf_content from lab12_saved_reports where task_id = ?",
                (rs, row) -> rs.getBytes(1), taskId).stream().findFirst();
    }

    public void save(long taskId, byte[] pdf, Instant createdAt) {
        jdbc.update("insert into lab12_saved_reports (task_id, pdf_content, created_at) values (?, ?, ?)",
                taskId, pdf, Timestamp.from(createdAt));
    }
}
