package org.bbyriny.backend.service;

import org.bbyriny.backend.entity.ImportOperation;
import org.bbyriny.backend.entity.ImportStatus;
import org.bbyriny.backend.repository.ImportOperationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class ImportHistoryService {
    private final ImportOperationRepository repository;
    private final FileStorageService storage;

    public ImportHistoryService(ImportOperationRepository repository, FileStorageService storage) {
        this.repository = repository;
        this.storage = storage;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ImportOperation start(String username, String fileName) {
        ImportOperation operation = operation(username, fileName, ImportStatus.PROCESSING);
        operation.setObjectKey("imports/" + UUID.randomUUID() + ".json");
        return repository.save(operation);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void invalidFile(String username, String fileName) {
        ImportOperation operation = operation(username, fileName, ImportStatus.FAILED);
        operation.setCleanupCompleted(true);
        repository.save(operation);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ImportOperation recover(Long id, boolean fileFound) {
        ImportOperation operation = repository.findLockedById(id).orElse(null);
        if (operation != null && operation.getStatus() != ImportStatus.SUCCESS
                && operation.getObjectKey() != null && (!operation.isCleanupCompleted() || fileFound)) {
            if (!fileFound || storage.exists(operation.getObjectKey())) {
                storage.delete(operation.getObjectKey());
            }
            operation.setStatus(ImportStatus.FAILED);
            operation.setAddedCount(null);
            operation.setCleanupCompleted(true);
            repository.flush();
        }
        return operation;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ImportOperation failed(Long id) {
        ImportOperation operation = repository.findLockedById(id).orElse(null);
        if (operation != null && operation.getStatus() != ImportStatus.SUCCESS) {
            operation.setStatus(ImportStatus.FAILED);
            operation.setAddedCount(null);
        }
        return operation;
    }

    private ImportOperation operation(String username, String fileName, ImportStatus status) {
        ImportOperation operation = new ImportOperation();
        operation.setUsername(username);
        operation.setFileName(fileName);
        operation.setStatus(status);
        operation.setStartedAt(Instant.now());
        return operation;
    }
}
