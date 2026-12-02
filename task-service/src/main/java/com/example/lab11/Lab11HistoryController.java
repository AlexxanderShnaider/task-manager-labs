package com.example.lab11;

import com.example.entity.Task;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/audit")
@RequiredArgsConstructor
public class Lab11HistoryController {
    private final EntityManager entityManager;

    @GetMapping("/{type}/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> history(@PathVariable String type, @PathVariable Long id) {
        Class<?> entityClass = switch (type) {
            case "tasks" -> Task.class;
            case "import-runs" -> TaskCsvImportRun.class;
            case "import-skips" -> TaskCsvImportSkip.class;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown audit entity");
        };
        var reader = AuditReaderFactory.get(entityManager);
        @SuppressWarnings("unchecked")
        List<Object[]> revisions = reader.createQuery()
                .forRevisionsOfEntity(entityClass, false, true)
                .add(AuditEntity.id().eq(id))
                .addOrder(AuditEntity.revisionNumber().asc())
                .getResultList();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : revisions) {
            Lab11RevisionEntity revision = (Lab11RevisionEntity) row[1];
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("revision", revision.getId());
            entry.put("at", Instant.ofEpochMilli(revision.getTimestamp()));
            entry.put("actor", revision.getActor());
            entry.put("type", row[2].toString());
            entry.put("snapshot", row[0]);
            result.add(entry);
        }
        return result;
    }
}
