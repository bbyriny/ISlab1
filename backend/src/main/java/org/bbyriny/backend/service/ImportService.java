package org.bbyriny.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.bbyriny.backend.dto.ImportDragon;
import org.bbyriny.backend.dto.UserInfo;
import org.bbyriny.backend.entity.ImportOperation;
import org.bbyriny.backend.entity.ImportStatus;
import org.bbyriny.backend.entity.Role;
import org.bbyriny.backend.exception.ForbiddenException;
import org.bbyriny.backend.exception.NotFoundException;
import org.bbyriny.backend.repository.ImportOperationRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.core.exc.StreamReadException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;

@Service
public class ImportService {
    private static final Logger log = LoggerFactory.getLogger(ImportService.class);

    private final ImportWorker worker;
    private final ImportOperationRepository historyRepository;
    private final ImportHistoryService history;
    private final FileStorageService storage;
    private final ImportFailure failure;
    private final ObjectMapper mapper;
    private final SimpMessagingTemplate messagingTemplate;
    private final TransactionTemplate transaction;

    public ImportService(ImportWorker worker, ImportOperationRepository historyRepository,
                         ImportHistoryService history, FileStorageService storage, ImportFailure failure,
                         ObjectMapper mapper, SimpMessagingTemplate messagingTemplate,
                         PlatformTransactionManager transactionManager) {
        this.worker = worker;
        this.historyRepository = historyRepository;
        this.history = history;
        this.storage = storage;
        this.failure = failure;
        this.mapper = mapper;
        this.messagingTemplate = messagingTemplate;
        this.transaction = new TransactionTemplate(transactionManager);
        this.transaction.setIsolationLevel(TransactionDefinition.ISOLATION_SERIALIZABLE);
    }

    public ImportOperation importFile(MultipartFile file, UserInfo user) {
        String fileName = fileName(file);
        byte[] bytes;
        List<ImportDragon> items;
        try {
            bytes = read(file);
            items = parse(bytes);
        } catch (RuntimeException e) {
            history.invalidFile(user.username(), fileName);
            notifyHistory();
            throw e;
        }
        ImportOperation started = history.start(user.username(), fileName);
        try {
            ImportOperation result = transaction.execute(status -> {
                ImportOperation operation = historyRepository.findLockedById(started.getId())
                        .orElseThrow(() -> new IllegalStateException("Импорт уже обрабатывается"));
                if (operation.getStatus() != ImportStatus.PROCESSING) {
                    throw new IllegalStateException("Импорт уже завершён");
                }
                storage.save(operation.getObjectKey(), bytes);
                failure.afterUpload();
                int count = worker.importAll(items);
                operation.setStatus(ImportStatus.SUCCESS);
                operation.setAddedCount(count);
                historyRepository.flush();
                return operation;
            });
            notifyHistory();
            return result;
        } catch (RuntimeException e) {
            try {
                ImportOperation result = history.failed(started.getId());
                if (result != null && result.getStatus() == ImportStatus.SUCCESS) {
                    notifyHistory();
                    return result;
                }
                if (result != null) {
                    history.recover(started.getId(), false);
                }
            } catch (RuntimeException cleanupError) {
                e.addSuppressed(cleanupError);
                log.warn("Завершение импорта {} будет проверено повторно", started.getId(), cleanupError);
            }
            notifyHistory();
            throw e;
        }
    }

    public List<ImportOperation> history(UserInfo user) {
        if (user.role() == Role.ADMIN) {
            return historyRepository.findAllByOrderByIdDesc();
        }
        return historyRepository.findByUsernameOrderByIdDesc(user.username());
    }

    public ImportOperation downloadable(Long id, UserInfo user) {
        ImportOperation operation = historyRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Операция импорта не найдена"));
        if (user.role() != Role.ADMIN && !operation.getUsername().equals(user.username())) {
            throw new ForbiddenException("Файл другого пользователя недоступен");
        }
        if (operation.getStatus() != ImportStatus.SUCCESS || operation.getObjectKey() == null) {
            throw new NotFoundException("У этой операции нет сохранённого файла");
        }
        return operation;
    }

    public byte[] download(ImportOperation operation) {
        return storage.download(operation.getObjectKey());
    }

    private void notifyHistory() {
        try {
            messagingTemplate.convertAndSend("/topic/imports", "changed");
        } catch (RuntimeException e) {
            log.warn("Не удалось отправить обновление истории импорта", e);
        }
    }

    private String fileName(MultipartFile file) {
        if (file == null || file.getOriginalFilename() == null) {
            return "import.json";
        }
        String name = file.getOriginalFilename().replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        return name.isBlank() ? "import.json" : name.substring(0, Math.min(name.length(), 255));
    }

    private byte[] read(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Файл не выбран или пустой");
        }
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new IllegalArgumentException("Не удалось прочитать файл. Попробуйте загрузить его ещё раз.");
        }
    }

    private List<ImportDragon> parse(byte[] bytes) {
        List<ImportDragon> items;
        try {
            items = mapper.readValue(bytes, new TypeReference<List<ImportDragon>>() {});
        } catch (StreamReadException e) {
            String location = e.getLocation() == null || e.getLocation().getLineNr() <= 0
                    ? "" : " в строке " + e.getLocation().getLineNr();
            throw new IllegalArgumentException("Ошибка синтаксиса JSON" + location
                    + ". Проверьте кавычки, запятые и скобки.");
        } catch (JacksonException e) {
            throw new IllegalArgumentException("Некорректные данные JSON. Файл должен содержать массив драконов с правильными типами полей.");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("В файле нет ни одного дракона");
        }
        return items;
    }
}
