package com.ass.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ass.exceptions.ImageTooLargeException;
import com.ass.exceptions.InvalidImageException;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Random;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ImageShrinkerTest {

    private static final int MAX_BYTES = 10 * 1024 * 1024;

    private final ImageShrinker imageShrinker = new ImageShrinker();

    @ParameterizedTest
    @CsvSource({
        "2000,1000,800,400",
        "1000,4000,200,800",
        "801,801,800,800",
        "800,600,800,600",
        "64,32,64,32",
        "5000,2,800,1"
    })
    void theLongestSideFitsAndSmallPicturesKeepTheirSize(int width, int height, int newWidth, int newHeight)
            throws IOException {
        BufferedImage shrunk = shrink(png(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)));

        assertThat(shrunk.getWidth()).isEqualTo(newWidth);
        assertThat(shrunk.getHeight()).isEqualTo(newHeight);
    }

    @Test
    void aPhotoBecomesASmallJpeg() throws IOException {
        BufferedImage photo = new BufferedImage(1600, 1200, BufferedImage.TYPE_INT_RGB);
        Random random = new Random(1);
        for (int y = 0; y < 1200; y++) {
            for (int x = 0; x < 1600; x++) {
                photo.setRGB(x, y, new Color(x / 8, y / 8, 100 + random.nextInt(20)).getRGB());
            }
        }
        byte[] original = png(photo);

        byte[] shrunk = imageShrinker.shrink(original, MAX_BYTES, 800);

        assertThat(ImageService.detectContentType(shrunk)).isEqualTo("image/jpeg");
        assertThat(shrunk.length).isLessThan(original.length / 10);
    }

    @Test
    void transparencyIsKept() throws IOException {
        BufferedImage picture = new BufferedImage(1600, 1600, BufferedImage.TYPE_INT_ARGB);
        picture.setRGB(0, 0, 1, 1, new int[] {Color.RED.getRGB()}, 0, 1);

        byte[] shrunk = imageShrinker.shrink(png(picture), MAX_BYTES, 800);

        assertThat(ImageService.detectContentType(shrunk)).isEqualTo("image/png");
        assertThat(read(shrunk).getRGB(400, 400) >>> 24).isZero();
    }

    // The stored picture is 40 x 30, red in its top left quarter and blue elsewhere.
    @ParameterizedTest
    @CsvSource({
        "photo-upright.jpg,40,30,5,5",
        "photo-upside-down.jpg,40,30,35,25",
        "photo-held-right.jpg,30,40,25,5",
        "photo-held-left.jpg,30,40,5,35"
    })
    void aPhotoIsTurnedUprightAndLosesItsHiddenData(String file, int width, int height, int redX, int redY)
            throws IOException {
        byte[] original = resource(file);
        assertThat(new String(original, StandardCharsets.ISO_8859_1)).contains("Exif");

        byte[] shrunk = imageShrinker.shrink(original, MAX_BYTES, 800);

        assertThat(new String(shrunk, StandardCharsets.ISO_8859_1)).doesNotContain("Exif");
        BufferedImage picture = read(shrunk);
        assertThat(picture.getWidth()).isEqualTo(width);
        assertThat(picture.getHeight()).isEqualTo(height);
        assertThat(new Color(picture.getRGB(redX, redY)).getRed()).isGreaterThan(200);
        assertThat(new Color(picture.getRGB(width - 1 - redX, height - 1 - redY)).getRed())
                .isLessThan(50);
    }

    @Test
    void webpIsReadAndStoredAsSomethingElse() throws IOException {
        byte[] shrunk = imageShrinker.shrink(resource("picture.webp"), MAX_BYTES, 20);

        assertThat(ImageService.detectContentType(shrunk)).isIn("image/png", "image/jpeg");
        assertThat(read(shrunk).getWidth()).isEqualTo(20);
        assertThat(read(shrunk).getHeight()).isEqualTo(15);
    }

    @Test
    void aSmallFileThatUnpacksIntoAnEnormousPictureIsRefused() throws IOException {
        byte[] enormous = png(new BufferedImage(8000, 8000, BufferedImage.TYPE_BYTE_BINARY));
        assertThat(enormous.length).isLessThan(100_000);

        assertThatThrownBy(() -> imageShrinker.shrink(enormous, MAX_BYTES, 800))
                .isInstanceOf(InvalidImageException.class)
                .hasMessage("The image must have at most 50 million pixels");
    }

    @Test
    void damagedAndOtherFilesAreRefused() throws IOException {
        byte[] png = png(new BufferedImage(100, 100, BufferedImage.TYPE_INT_RGB));
        for (byte[] damaged : new byte[][] {
            Arrays.copyOf(png, 20),
            Arrays.copyOf(resource("picture.webp"), 16),
            Arrays.copyOf(resource("photo-upright.jpg"), 30)
        }) {
            assertThatThrownBy(() -> imageShrinker.shrink(damaged, MAX_BYTES, 800))
                    .isInstanceOf(InvalidImageException.class)
                    .hasMessage("This image can't be read. Is the file damaged?");
        }
        assertThatThrownBy(() -> imageShrinker.shrink("hello".getBytes(StandardCharsets.UTF_8), MAX_BYTES, 800))
                .isInstanceOf(InvalidImageException.class)
                .hasMessage("Only PNG, JPEG and WebP images are accepted");
        assertThatThrownBy(() -> imageShrinker.shrink(png, png.length - 1, 800))
                .isInstanceOf(ImageTooLargeException.class);
    }

    private BufferedImage shrink(byte[] data) throws IOException {
        return read(imageShrinker.shrink(data, MAX_BYTES, 800));
    }

    private static BufferedImage read(byte[] data) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(data));
    }

    private static byte[] png(BufferedImage image) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    private static byte[] resource(String file) throws IOException {
        try (InputStream input = ImageShrinkerTest.class.getResourceAsStream("/images/" + file)) {
            return input.readAllBytes();
        }
    }
}
