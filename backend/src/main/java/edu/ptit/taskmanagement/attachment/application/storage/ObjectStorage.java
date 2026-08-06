package edu.ptit.taskmanagement.attachment.application.storage;

import java.io.InputStream;

public interface ObjectStorage {
    void store(String objectKey, InputStream inputStream, long size, String contentType);

    StoredObject load(String objectKey);

    void delete(String objectKey);
}
