package com.trustage.job.storage;

import com.trustage.job.exception.InvalidPhotoException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PhotoTypeTests {

    @Test
    void recognizesPhotosByContent() {
        assertThat(PhotoType.of(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1})).isEqualTo(PhotoType.JPEG);
        assertThat(PhotoType.of(new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1}))
                .isEqualTo(PhotoType.PNG);
    }

    @Test
    void rejectsEverythingElse() {
        for (byte[] content : new byte[][]{{}, {(byte) 0xFF}, "<html>".getBytes(), "GIF89a..".getBytes()}) {
            assertThatThrownBy(() -> PhotoType.of(content)).isInstanceOf(InvalidPhotoException.class);
        }
    }
}
