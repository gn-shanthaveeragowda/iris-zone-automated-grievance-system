package com.iriszone.service;

import com.iriszone.exception.AppException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.UUID;

/**
 * Stores citizen/councillor evidence photos.
 *
 * File type is determined by inspecting the actual bytes of the upload, not by trusting the
 * client-supplied Content-Type header. A client can set that header to anything it likes
 * (verified during audit: a PHP file declared as "image/jpeg" was previously accepted and
 * stored). JPEG/PNG are verified by actually decoding the image with the JDK's built-in
 * ImageIO; WebP has no built-in JDK decoder, so it is verified by its RIFF/WEBP magic-byte
 * signature instead. Either way, a script or executable disguised with an image Content-Type
 * is now rejected because its bytes don't decode as, or start with, a real image signature.
 */
@Service
public class FileStorageService {
    private static final long MAX_BYTES = 10L * 1024 * 1024;

    private final Path complaints, resolutions;

    public FileStorageService(@Value("${app.upload.complaints}") String c, @Value("${app.upload.resolutions}") String r) {
        complaints = Path.of(c).toAbsolutePath().normalize();
        resolutions = Path.of(r).toAbsolutePath().normalize();
        try {
            Files.createDirectories(complaints);
            Files.createDirectories(resolutions);
        } catch (IOException e) {
            throw new AppException("upload.initFailed", "Unable to initialize image storage");
        }
    }

    private static final int MIN_SIDE = 200;      // smaller images cannot be verified reliably
    private static final int MAX_SIDE = 12000;    // guards against decompression bombs

    /**
     * Validates evidence WITHOUT storing it: real file signature, size, decodability and pixel dimensions.
     * Called before the image is sent to the AI so unsupported or corrupt files never reach it.
     */
    public void validateImage(MultipartFile f) {
        if (f == null || f.isEmpty()) {
            throw new AppException("upload.required", "An image is required");
        }
        if (f.getSize() > MAX_BYTES) {
            throw new AppException("upload.tooLarge", "The image is too large (limit 10 MB). Please retake it at a lower resolution.");
        }
        byte[] bytes;
        try {
            bytes = f.getBytes();
        } catch (IOException e) {
            throw new AppException("upload.unreadable", "Could not read the uploaded image");
        }
        if (detectRealImageExtension(bytes) == null) {
            throw new AppException("upload.invalidType", "Only genuine JPEG, PNG, or WebP images are accepted");
        }
        int[] dims = isWebp(bytes) ? webpDimensions(bytes) : imageIoDimensions(bytes);
        if (dims == null) {
            throw new AppException("upload.invalidType", "Only genuine JPEG, PNG, or WebP images are accepted");
        }
        if (Math.min(dims[0], dims[1]) < MIN_SIDE) {
            throw new AppException("upload.tooSmall", "The image is too small to verify (minimum 200 x 200 pixels). Please take a closer, higher-resolution photo.");
        }
        if (Math.max(dims[0], dims[1]) > MAX_SIDE) {
            throw new AppException("upload.invalidType", "Only genuine JPEG, PNG, or WebP images are accepted");
        }
    }

    private int[] imageIoDimensions(byte[] bytes) {
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (iis == null) return null;
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            while (readers.hasNext()) {
                ImageReader reader = readers.next();
                try {
                    reader.setInput(iis);
                    return new int[]{reader.getWidth(0), reader.getHeight(0)};
                } catch (Exception ignored) {
                    // try next reader
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException ignored) {
        }
        return null;
    }

    /** Reads width/height from the WebP header (VP8, VP8L or VP8X); null when the header is not parseable. */
    static int[] webpDimensions(byte[] b) {
        if (b.length < 30) return null;
        String chunk = new String(b, 12, 4, java.nio.charset.StandardCharsets.US_ASCII);
        switch (chunk) {
            case "VP8 ": {
                int w = ((b[26] & 0xFF) | ((b[27] & 0xFF) << 8)) & 0x3FFF;
                int h = ((b[28] & 0xFF) | ((b[29] & 0xFF) << 8)) & 0x3FFF;
                return w > 0 && h > 0 ? new int[]{w, h} : null;
            }
            case "VP8L": {
                if ((b[20] & 0xFF) != 0x2F) return null;
                int bits = (b[21] & 0xFF) | ((b[22] & 0xFF) << 8) | ((b[23] & 0xFF) << 16) | ((b[24] & 0xFF) << 24);
                return new int[]{(bits & 0x3FFF) + 1, ((bits >> 14) & 0x3FFF) + 1};
            }
            case "VP8X": {
                int w = 1 + ((b[24] & 0xFF) | ((b[25] & 0xFF) << 8) | ((b[26] & 0xFF) << 16));
                int h = 1 + ((b[27] & 0xFF) | ((b[28] & 0xFF) << 8) | ((b[29] & 0xFF) << 16));
                return new int[]{w, h};
            }
            default:
                return null;
        }
    }

    public String saveComplaint(MultipartFile f) {
        return save(f, complaints, "complaints");
    }

    public String saveResolution(MultipartFile f) {
        return save(f, resolutions, "resolutions");
    }

    private String save(MultipartFile f, Path dir, String web) {
        if (f == null || f.isEmpty()) {
            throw new AppException("upload.required", "An image is required");
        }
        if (f.getSize() > MAX_BYTES) {
            throw new AppException("upload.tooLarge", "The image is too large (limit 10 MB). Please retake it at a lower resolution.");
        }

        byte[] bytes;
        try {
            bytes = f.getBytes();
        } catch (IOException e) {
            throw new AppException("upload.unreadable", "Could not read the uploaded image");
        }

        String ext = detectRealImageExtension(bytes);
        if (ext == null) {
            throw new AppException("upload.invalidType", "Only genuine JPEG, PNG, or WebP images are accepted");
        }

        // Filename is always a fresh server-generated UUID; the client's original filename
        // (and anything it might contain, such as path-traversal sequences) is never used.
        String name = UUID.randomUUID() + ext;
        Path target = dir.resolve(name).normalize();
        if (!target.startsWith(dir)) {
            throw new AppException("upload.invalidPath", "Invalid file path");
        }
        try {
            Files.write(target, bytes);
        } catch (IOException e) {
            throw new AppException("upload.storeFailed", "Could not store the image");
        }
        return "/uploads/" + web + "/" + name;
    }

    /** Returns ".jpg", ".png", ".webp" based on the file's real content, or null if it isn't one. */
    private String detectRealImageExtension(byte[] bytes) {
        if (isWebp(bytes)) {
            return ".webp";
        }
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (iis == null) {
                return null;
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            while (readers.hasNext()) {
                ImageReader reader = readers.next();
                try {
                    reader.setInput(iis);
                    // Actually decode the image dimensions; a truncated/corrupt/non-image
                    // payload with a matching header will fail here.
                    int width = reader.getWidth(0);
                    int height = reader.getHeight(0);
                    if (width <= 0 || height <= 0 || width > 12000 || height > 12000) {
                        return null;
                    }
                    String format = reader.getFormatName().toLowerCase();
                    if (format.contains("jpeg") || format.contains("jpg")) {
                        return ".jpg";
                    }
                    if (format.contains("png")) {
                        return ".png";
                    }
                    return null; // decodable but not a type we accept (e.g. bmp/gif)
                } catch (Exception ignored) {
                    // try the next candidate reader, if any
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException ignored) {
        }
        return null;
    }

    private boolean isWebp(byte[] bytes) {
        if (bytes.length < 12) {
            return false;
        }
        boolean riff = bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F';
        boolean webp = bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
        return riff && webp;
    }
}
