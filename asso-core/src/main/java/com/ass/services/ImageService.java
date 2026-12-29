package com.ass.services;

import com.ass.domain.image.Image;
import com.ass.domain.image.ImageBuilder;
import com.ass.exceptions.ImageNotFoundException;
import com.ass.exceptions.ImageTooLargeException;
import com.ass.exceptions.InvalidImageException;
import com.ass.genericrepositories.ImageCoreRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Images stored in the database (ADR-004). The type is detected from the file's first bytes (its "magic
 * number"), never taken from the declared content type, which the uploader controls. Only PNG, JPEG and
 * WebP are accepted: an SVG can carry scripts.
 */
@Service
public class ImageService {

    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final byte[] JPEG_SIGNATURE = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] RIFF = "RIFF".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] WEBP = "WEBP".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    private ImageCoreRepository imageCoreRepository;

    /**
     * Validates and stores an image.
     *
     * @param maxBytes the largest accepted size
     * @return the new image's id
     */
    public long create(byte[] data, int maxBytes) {
        requireSize(data, maxBytes);
        return imageCoreRepository.create(ImageBuilder.builder()
                .contentType(detectContentType(data))
                .data(data)
                .sha256(sha256(data))
                .build());
    }

    public Image getImage(long id) {
        return imageCoreRepository.findById(id).orElseThrow(() -> new ImageNotFoundException(id));
    }

    public void delete(long id) {
        imageCoreRepository.deleteById(id);
    }

    static void requireSize(byte[] data, int maxBytes) {
        if (data.length == 0) {
            throw new InvalidImageException("The file is empty");
        }
        if (data.length > maxBytes) {
            throw new ImageTooLargeException(
                    String.format("The image must be at most %d MB", maxBytes / (1024 * 1024)));
        }
    }

    /** Throws {@link InvalidImageException} for anything but a PNG, JPEG or WebP. */
    public static String detectContentType(byte[] data) {
        if (startsWith(data, PNG_SIGNATURE)) {
            return "image/png";
        }
        if (startsWith(data, JPEG_SIGNATURE)) {
            return "image/jpeg";
        }
        // WebP: "RIFF", 4 bytes of size, then "WEBP".
        if (startsWith(data, RIFF) && data.length >= 12 && Arrays.equals(data, 8, 12, WEBP, 0, 4)) {
            return "image/webp";
        }
        throw new InvalidImageException("Only PNG, JPEG and WebP images are accepted");
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        return data.length >= prefix.length && Arrays.equals(data, 0, prefix.length, prefix, 0, prefix.length);
    }

    private static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            // Every Java platform must provide SHA-256, so this cannot happen.
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
