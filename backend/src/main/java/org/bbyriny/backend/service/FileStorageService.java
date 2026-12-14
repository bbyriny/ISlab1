package org.bbyriny.backend.service;

import org.bbyriny.backend.exception.StorageException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.io.UncheckedIOException;
import java.util.List;

@Service
public class FileStorageService {
    private final S3Client client;
    private final String bucket;

    public FileStorageService(S3Client client, @Value("${app.storage.bucket}") String bucket) {
        this.client = client;
        this.bucket = bucket;
    }

    public void save(String key, byte[] bytes) {
        try {
            client.putObject(request -> request
                            .bucket(bucket)
                            .key(key)
                            .contentType("application/json"),
                    RequestBody.fromBytes(bytes));
        } catch (SdkException | UncheckedIOException e) {
            throw new StorageException("Не удалось сохранить файл в хранилище", e);
        }
    }

    public byte[] download(String key) {
        try {
            return client.getObjectAsBytes(request -> request.bucket(bucket).key(key)).asByteArray();
        } catch (SdkException | UncheckedIOException e) {
            throw new StorageException("Не удалось скачать файл из хранилища", e);
        }
    }

    public void delete(String key) {
        try {
            client.deleteObject(request -> request.bucket(bucket).key(key));
        } catch (SdkException | UncheckedIOException e) {
            throw new StorageException("Не удалось удалить файл из хранилища", e);
        }
    }

    public boolean exists(String key) {
        try {
            client.headObject(request -> request.bucket(bucket).key(key));
            return true;
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return false;
            }
            throw new StorageException("Не удалось проверить файл в хранилище", e);
        } catch (SdkException | UncheckedIOException e) {
            throw new StorageException("Не удалось проверить файл в хранилище", e);
        }
    }

    public FilePage list(String token) {
        try {
            var result = client.listObjectsV2(request -> request
                    .bucket(bucket)
                    .prefix("imports/")
                    .maxKeys(1000)
                    .continuationToken(token));
            return new FilePage(result.contents().stream().map(S3Object::key).toList(),
                    Boolean.TRUE.equals(result.isTruncated()) ? result.nextContinuationToken() : null);
        } catch (SdkException | UncheckedIOException e) {
            throw new StorageException("Не удалось получить список файлов в хранилище", e);
        }
    }

    public record FilePage(List<String> keys, String nextToken) {}
}
