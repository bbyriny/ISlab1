package org.bbyriny.backend.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.ColumnDefault;
import java.time.Instant;

@Entity
@Table(name = "import_operation")
public class ImportOperation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(nullable = false, updatable = false)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ImportStatus status;

    @Column(nullable = false)
    private String username;

    @Column(name = "added_count")
    private Integer addedCount;

    private String fileName;

    @Column(name = "object_key")
    private String objectKey;

    private Instant startedAt;

    @Column(nullable = false)
    @ColumnDefault("false")
    private boolean cleanupCompleted;

    public Long getId() {
        return id;
    }

    public ImportStatus getStatus() {
        return status;
    }
    public void setStatus(ImportStatus status) {
        this.status = status;
    }

    public String getUsername() {
        return username;
    }
    public void setUsername(String username) {
        this.username = username;
    }

    public Integer getAddedCount() {
        return addedCount;
    }
    public void setAddedCount(Integer addedCount) {
        this.addedCount = addedCount;
    }

    public String getFileName() {
        return fileName;
    }
    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getObjectKey() {
        return objectKey;
    }
    public void setObjectKey(String objectKey) {
        this.objectKey = objectKey;
    }

    public Instant getStartedAt() {
        return startedAt;
    }
    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public boolean isCleanupCompleted() {
        return cleanupCompleted;
    }
    public void setCleanupCompleted(boolean cleanupCompleted) {
        this.cleanupCompleted = cleanupCompleted;
    }
}
