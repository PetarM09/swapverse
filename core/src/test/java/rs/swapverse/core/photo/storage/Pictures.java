package rs.swapverse.core.photo.storage;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;

/** Small photos for tests: the left half is red, the right half is blue. */
public final class Pictures {
    public static final String SECRET = "45.2551,19.8451";
    /** Where the JFIF part written by the JDK ends. */
    static final int AFTER_JFIF = 20;
    static final int BEFORE_JFIF = 2;

    private Pictures() {}

    public static byte[] jpg(int width, int height) {
        return bytes(picture(width, height, BufferedImage.TYPE_INT_RGB), "jpg");
    }

    /** Held upright, so its longer side is the height. */
    public static byte[] jpgFromAPhone(int width, int height) {
        return withExif(jpg(width, height), BEFORE_JFIF);
    }

    public static byte[] transparentPng(int width, int height) {
        return bytes(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png");
    }

    public static String size(byte[] file) {
        BufferedImage picture = read(file);
        return picture.getWidth() + "x" + picture.getHeight();
    }

    public static String colorInTheMiddle(byte[] file) {
        BufferedImage picture = read(file);
        return Integer.toHexString(picture.getRGB(picture.getWidth() / 2, picture.getHeight() / 2)).substring(2);
    }

    static BufferedImage picture(int width, int height, int type) {
        BufferedImage picture = new BufferedImage(width, height, type);
        Graphics2D canvas = picture.createGraphics();
        canvas.setColor(Color.RED);
        canvas.fillRect(0, 0, width / 2, height);
        canvas.setColor(Color.BLUE);
        canvas.fillRect(width / 2, 0, width - width / 2, height);
        canvas.dispose();
        return picture;
    }

    static byte[] bytes(BufferedImage picture, String type) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(picture, type, out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static BufferedImage read(byte[] file) {
        try {
            return ImageIO.read(new ByteArrayInputStream(file));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Adds what a camera writes: the phone was turned (6 = needs a quarter turn clockwise), and a place. */
    static byte[] withExif(byte[] jpg, int position) {
        byte[] text = (SECRET + "\0").getBytes(StandardCharsets.US_ASCII);
        ByteBuffer exif = ByteBuffer.allocate(4 + 6 + 8 + 2 + 2 * 12 + 4 + text.length);
        exif.putShort((short) 0xFFE1).putShort((short) (exif.capacity() - 2)).put("Exif\0\0".getBytes(StandardCharsets.US_ASCII));
        exif.put("MM".getBytes(StandardCharsets.US_ASCII)).putShort((short) 42).putInt(8).putShort((short) 2);
        exif.putShort((short) 0x010E).putShort((short) 2).putInt(text.length).putInt(8 + 2 + 2 * 12 + 4);
        exif.putShort((short) 0x0112).putShort((short) 3).putInt(1).putShort((short) 6).putShort((short) 0);
        exif.putInt(0).put(text);
        return ByteBuffer.allocate(jpg.length + exif.capacity()).put(jpg, 0, position).put(exif.array())
                .put(jpg, position, jpg.length - position).array();
    }
}
