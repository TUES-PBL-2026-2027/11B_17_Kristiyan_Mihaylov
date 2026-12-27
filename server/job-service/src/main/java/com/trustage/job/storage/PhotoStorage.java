package com.trustage.job.storage;

import org.springframework.core.io.Resource;

public interface PhotoStorage {
    String save(byte[] content, String extension);

    Resource load(String fileName);

    void delete(String fileName);
}
