package com.ass.services;

import com.ass.exceptions.InvalidImageException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataFormatImpl;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.springframework.stereotype.Service;
import org.w3c.dom.NodeList;

/**
 * Makes an uploaded picture small enough to keep in the database (ADR-004). The picture is drawn again, so nothing else
 * in the file survives: not where a photo was taken, and of an animation only the first frame.
 */
@Service
public class ImageShrinker {

    /** A small file can unpack into an enormous picture. This is far more than a normal phone photo (12 million). */
    static final int MAX_PIXELS = 50_000_000;

    private static final float JPEG_QUALITY = 0.85f;

    /**
     * Returns the picture as a PNG or JPEG whose sides are at most {@code maxSide}, with its proportions. A smaller one
     * keeps its size. One at a time, because unpacking takes memory.
     */
    public synchronized byte[] shrink(byte[] data, int maxBytes, int maxSide) {
        ImageService.requireSize(data, maxBytes);
        ImageService.detectContentType(data);
        try {
            return encode(readUpright(data, maxSide));
        } catch (IOException | RuntimeException e) {
            if (e instanceof InvalidImageException invalidImageException) {
                throw invalidImageException;
            }
            // The readers throw all kinds of exceptions on a damaged file.
            throw new InvalidImageException("This image can't be read. Is the file damaged?");
        }
    }

    private static BufferedImage readUpright(byte[] data, int maxSide) throws IOException {
        try (ImageInputStream input = new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
            ImageReader reader = ImageIO.getImageReaders(input).next();
            try {
                reader.setInput(input);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if ((long) width * height > MAX_PIXELS) {
                    throw new InvalidImageException(
                            String.format("The image must have at most %d million pixels", MAX_PIXELS / 1_000_000));
                }
                // Skips pixels while reading, down to twice the size needed: a large photo never sits in memory whole.
                ImageReadParam readParam = reader.getDefaultReadParam();
                int step = Math.max(1, Math.max(width, height) / (2 * maxSide));
                readParam.setSourceSubsampling(step, step, 0, 0);
                return draw(reader.read(0, readParam), maxSide, quarterTurns(reader.getImageMetadata(0)));
            } finally {
                reader.dispose();
            }
        }
    }

    /** How often to turn the picture a quarter clockwise: phones store a photo sideways, with a note on how it was held. */
    private static int quarterTurns(IIOMetadata metadata) {
        if (metadata == null || !metadata.isStandardMetadataFormatSupported()) {
            return 0;
        }
        NodeList orientations = ((IIOMetadataNode) metadata.getAsTree(IIOMetadataFormatImpl.standardMetadataFormatName))
                .getElementsByTagName("ImageOrientation");
        if (orientations.getLength() == 0) {
            return 0;
        }
        // Named after how the picture was turned, so this undoes it.
        return switch (((IIOMetadataNode) orientations.item(0)).getAttribute("value")) {
            case "Rotate270" -> 1;
            case "Rotate180" -> 2;
            case "Rotate90" -> 3;
            default -> 0;
        };
    }

    private static BufferedImage draw(BufferedImage source, int maxSide, int quarterTurns) {
        double scale = Math.min(1, (double) maxSide / Math.max(source.getWidth(), source.getHeight()));
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        boolean sideways = quarterTurns % 2 == 1;
        BufferedImage target = new BufferedImage(
                sideways ? height : width,
                sideways ? width : height,
                isTransparent(source) ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = target.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            // Around the middle: a quarter turn swaps the sides, and the middle stays the middle.
            AffineTransform turn =
                    AffineTransform.getTranslateInstance(target.getWidth() / 2.0, target.getHeight() / 2.0);
            turn.quadrantRotate(quarterTurns);
            turn.translate(-width / 2.0, -height / 2.0);
            graphics.transform(turn);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return target;
    }

    /** Whether anything really shines through: many pictures only say they could. */
    private static boolean isTransparent(BufferedImage image) {
        if (!image.getColorModel().hasAlpha()) {
            return false;
        }
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) >>> 24 != 255) {
                    return true;
                }
            }
        }
        return false;
    }

    /** PNG for transparency, which JPEG can't store. Otherwise the smaller one: JPEG for photos, PNG for pixel art. */
    private static byte[] encode(BufferedImage image) throws IOException {
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(image, "png", png);
        if (image.getColorModel().hasAlpha()) {
            return png.toByteArray();
        }
        byte[] jpeg = encodeJpeg(image);
        return jpeg.length < png.size() ? jpeg : png.toByteArray();
    }

    private static byte[] encodeJpeg(BufferedImage image) throws IOException {
        ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try (MemoryCacheImageOutputStream output = new MemoryCacheImageOutputStream(jpeg)) {
            ImageWriteParam writeParam = writer.getDefaultWriteParam();
            writeParam.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            writeParam.setCompressionQuality(JPEG_QUALITY);
            writer.setOutput(output);
            writer.write(null, new IIOImage(image, null, null), writeParam);
        } finally {
            writer.dispose();
        }
        return jpeg.toByteArray();
    }
}
