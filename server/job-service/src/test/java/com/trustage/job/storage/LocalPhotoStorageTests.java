package com.trustage.job.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class LocalPhotoStorageTests {
    private static final byte[] PHOTO = {1, 2, 3};

    @TempDir
    private Path temporaryDirectory;

    private PhotoStorage photoStorage;

    @BeforeEach
    void setUp() throws IOException {
        photoStorage = new LocalPhotoStorage(temporaryDirectory.resolve("photos"));
    }

    @Test
    void savedPhotoCanBeLoaded() throws IOException {
        String fileName = photoStorage.save(PHOTO, "jpg");

        assertThat(fileName).endsWith(".jpg");
        assertThat(photoStorage.load(fileName).getContentAsByteArray()).isEqualTo(PHOTO);
    }

    @Test
    void everyPhotoHasItsOwnName() {
        assertThat(photoStorage.save(PHOTO, "png")).isNotEqualTo(photoStorage.save(PHOTO, "png"));
    }

    @Test
    void deletedPhotoIsGone() {
        String fileName = photoStorage.save(PHOTO, "jpg");

        photoStorage.delete(fileName);
        photoStorage.delete(fileName);

        assertThat(photoStorage.load(fileName).exists()).isFalse();
    }
}
