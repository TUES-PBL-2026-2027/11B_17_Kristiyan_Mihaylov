package com.trustage.job.storage;

import com.trustage.job.exception.InvalidPhotoException;
import lombok.Getter;

import java.util.Arrays;

@Getter
public enum PhotoType {
    JPEG("jpg", "image/jpeg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}),
    PNG("png", "image/png", new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});

    private final String extension;
    private final String contentType;
    private final byte[] signature;

    PhotoType(String extension, String contentType, byte[] signature) {
        this.extension = extension;
        this.contentType = contentType;
        this.signature = signature;
    }

    public static PhotoType of(byte[] content) {
        return Arrays.stream(values())
                .filter(type -> type.matches(content))
                .findFirst()
                .orElseThrow(() -> new InvalidPhotoException("Only JPEG and PNG photos are allowed"));
    }

    private boolean matches(byte[] content) {
        return content.length > signature.length
                && Arrays.equals(content, 0, signature.length, signature, 0, signature.length);
    }
}
