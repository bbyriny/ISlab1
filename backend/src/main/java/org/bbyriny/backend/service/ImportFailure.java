package org.bbyriny.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ImportFailure {
    private final boolean failAfterUpload;
    private final long pauseAfterUploadMs;

    public ImportFailure(@Value("${app.import.fail-after-upload}") boolean failAfterUpload,
                          @Value("${app.import.pause-after-upload-ms}") long pauseAfterUploadMs) {
        this.failAfterUpload = failAfterUpload;
        this.pauseAfterUploadMs = pauseAfterUploadMs;
    }

    public void afterUpload() {
        if (pauseAfterUploadMs > 0) {
            try {
                Thread.sleep(pauseAfterUploadMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Импорт прерван", e);
            }
        }
        if (failAfterUpload) {
            throw new IllegalStateException("ошибка после сохранения файла");
        }
    }
}
