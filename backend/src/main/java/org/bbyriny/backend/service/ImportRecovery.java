package org.bbyriny.backend.service;

import org.bbyriny.backend.entity.ImportOperation;
import org.bbyriny.backend.entity.ImportStatus;
import org.bbyriny.backend.repository.ImportOperationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class ImportRecovery {
    private static final Logger log = LoggerFactory.getLogger(ImportRecovery.class);

    private final ImportOperationRepository repository;
    private final ImportHistoryService history;
    private final FileStorageService storage;
    private final SimpMessagingTemplate messaging;

    public ImportRecovery(ImportOperationRepository repository, ImportHistoryService history,
                          FileStorageService storage, SimpMessagingTemplate messaging) {
        this.repository = repository;
        this.history = history;
        this.storage = storage;
        this.messaging = messaging;
    }

    @Scheduled(fixedDelayString = "${app.import.recovery-delay-ms}",
            initialDelayString = "${app.import.recovery-delay-ms}")
    public void recover() {
        try {
            Instant before = Instant.now().minusSeconds(60);
            for (ImportOperation operation : repository.findByStatusInAndCleanupCompletedFalseAndObjectKeyIsNotNullAndStartedAtBefore(
                    List.of(ImportStatus.PROCESSING, ImportStatus.FAILED), before)) {
                recover(operation, false);
            }
            String token = null;
            do {
                var page = storage.list(token);
                if (!page.keys().isEmpty()) {
                    for (ImportOperation operation : repository.findByObjectKeyInAndStatusNotAndStartedAtBefore(
                            page.keys(), ImportStatus.SUCCESS, before)) {
                        recover(operation, true);
                    }
                }
                token = page.nextToken();
            } while (token != null);
        } catch (RuntimeException e) {
            log.warn("Не удалось проверить незавершённые импорты", e);
        }
    }

    private void recover(ImportOperation operation, boolean fileFound) {
        try {
            ImportOperation result = history.recover(operation.getId(), fileFound);
            if (result != null && result.getStatus() != operation.getStatus()) {
                messaging.convertAndSend("/topic/imports", "changed");
            }
        } catch (RuntimeException e) {
            log.warn("Восстановление импорта {} будет повторено", operation.getId(), e);
        }
    }
}
