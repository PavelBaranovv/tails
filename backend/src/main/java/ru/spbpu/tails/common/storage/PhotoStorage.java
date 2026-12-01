package ru.spbpu.tails.common.storage;

import java.io.InputStream;

public interface PhotoStorage {
    void upload(String objectKey, InputStream inputStream, long size, String contentType);

    String getUrl(String objectKey);

    void delete(String objectKey);
}
