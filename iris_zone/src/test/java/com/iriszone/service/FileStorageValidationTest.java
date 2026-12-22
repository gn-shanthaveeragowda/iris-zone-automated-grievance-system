package com.iriszone.service;

import com.iriszone.exception.AppException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageValidationTest {
    @TempDir Path dir;
    FileStorageService files;

    @BeforeEach
    void setUp() {
        files = new FileStorageService(dir.resolve("c").toString(), dir.resolve("r").toString());
    }

    private static byte[] image(String fmt, int w, int h) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB), fmt, out);
        return out.toByteArray();
    }

    private void expectKey(MockMultipartFile f, String key) {
        assertThatThrownBy(() -> files.validateImage(f)).isInstanceOf(AppException.class)
                .satisfies(e -> assertThat(((AppException) e).getMessageKey()).isEqualTo(key));
    }

    @Test
    void realJpegAndPng_atReasonableSize_arePassed() throws IOException {
        assertThatCode(() -> files.validateImage(new MockMultipartFile("e", "a.jpg", "image/jpeg", image("jpg", 400, 300)))).doesNotThrowAnyException();
        assertThatCode(() -> files.validateImage(new MockMultipartFile("e", "a.png", "image/png", image("png", 400, 300)))).doesNotThrowAnyException();
    }

    @Test
    void emptyCorruptedAndDisguisedFiles_areRejected() throws IOException {
        expectKey(new MockMultipartFile("e", "a.jpg", "image/jpeg", new byte[0]), "upload.required");
        expectKey(new MockMultipartFile("e", "a.jpg", "image/jpeg", "<?php system($_GET['c']); ?>".getBytes()), "upload.invalidType");
        byte[] truncated = image("jpg", 400, 300);
        expectKey(new MockMultipartFile("e", "a.jpg", "image/jpeg", java.util.Arrays.copyOf(truncated, 20)), "upload.invalidType");
        expectKey(new MockMultipartFile("e", "a.jpg", "image/jpeg", image("gif", 400, 300)), "upload.invalidType"); // decodable but unsupported type
    }

    @Test
    void tinyImages_areRejectedAsTooSmallToVerify() throws IOException {
        expectKey(new MockMultipartFile("e", "a.png", "image/png", image("png", 50, 50)), "upload.tooSmall");
    }

    @Test
    void webpHeaderDimensions_areParsed() {
        byte[] vp8x = new byte[40];
        System.arraycopy("RIFF".getBytes(), 0, vp8x, 0, 4);
        System.arraycopy("WEBP".getBytes(), 0, vp8x, 8, 4);
        System.arraycopy("VP8X".getBytes(), 0, vp8x, 12, 4);
        int w = 640 - 1, h = 480 - 1;
        vp8x[24] = (byte) w; vp8x[25] = (byte) (w >> 8); vp8x[26] = (byte) (w >> 16);
        vp8x[27] = (byte) h; vp8x[28] = (byte) (h >> 8); vp8x[29] = (byte) (h >> 16);
        assertThat(FileStorageService.webpDimensions(vp8x)).containsExactly(640, 480);
        assertThat(FileStorageService.webpDimensions(new byte[10])).isNull();
    }
}
