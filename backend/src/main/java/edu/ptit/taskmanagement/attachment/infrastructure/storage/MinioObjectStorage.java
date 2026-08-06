package edu.ptit.taskmanagement.attachment.infrastructure.storage;

import edu.ptit.taskmanagement.attachment.application.storage.ObjectStorage;
import edu.ptit.taskmanagement.attachment.application.storage.StoredObject;
import edu.ptit.taskmanagement.common.exception.ServiceUnavailableException;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
public class MinioObjectStorage implements ObjectStorage {
    private final MinioClient client;
    private final String bucket;

    public MinioObjectStorage(MinioClient client, @Value("${app.storage.bucket}") String bucket) {
        this.client = client;
        this.bucket = bucket;
    }

    @Override
    public void store(String objectKey, InputStream inputStream, long size, String contentType) {
        try {
            ensureBucketExists();
            client.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(inputStream, size, -1L)
                    .contentType(contentType)
                    .build());
        } catch (Exception exception) {
            throw unavailable(exception);
        }
    }

    @Override
    public StoredObject load(String objectKey) {
        try (GetObjectResponse response = client.getObject(GetObjectArgs.builder()
                .bucket(bucket)
                .object(objectKey)
                .build())) {
            return new StoredObject(response.readAllBytes());
        } catch (Exception exception) {
            throw unavailable(exception);
        }
    }

    @Override
    public void delete(String objectKey) {
        try {
            client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(objectKey).build());
        } catch (Exception exception) {
            throw unavailable(exception);
        }
    }

    private void ensureBucketExists() throws Exception {
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
    }

    private ServiceUnavailableException unavailable(Exception cause) {
        ServiceUnavailableException exception = new ServiceUnavailableException(
                "OBJECT_STORAGE_UNAVAILABLE",
                "Attachment storage is temporarily unavailable"
        );
        exception.initCause(cause);
        return exception;
    }
}
