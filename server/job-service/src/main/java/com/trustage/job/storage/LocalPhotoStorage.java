package com.trustage.job.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Component
public class LocalPhotoStorage implements PhotoStorage {
    private final Path directory;

    LocalPhotoStorage(@Value("${app.photos.directory}") Path directory) throws IOException {
        this.directory = Files.createDirectories(directory);
    }

    @Override
    public String save(byte[] content, String extension) {
        String fileName = UUID.randomUUID() + "." + extension;

        try {
            Files.write(directory.resolve(fileName), content);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        return fileName;
    }

    @Override
    public Resource load(String fileName) {
        return new FileSystemResource(directory.resolve(fileName));
    }

    @Override
    public void delete(String fileName) {
        try {
            Files.deleteIfExists(directory.resolve(fileName));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
