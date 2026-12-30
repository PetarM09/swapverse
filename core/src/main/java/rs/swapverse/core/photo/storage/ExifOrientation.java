package rs.swapverse.core.photo.storage;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import net.coobird.thumbnailator.util.exif.ExifUtils;
import net.coobird.thumbnailator.util.exif.Orientation;

/**
 * How a phone was held, from the EXIF part of a JPG. Read from the bytes, because the JDK refuses the
 * metadata of some phones (EXIF before JFIF) although the picture is fine.
 */
final class ExifOrientation {
    private static final byte[] EXIF = "Exif\0\0".getBytes(StandardCharsets.US_ASCII);
    private static final int APP1 = 0xE1;
    private static final int START_OF_PICTURE = 0xDA;

    private ExifOrientation() {}

    /** Null if it is not written or cannot be read. */
    static Orientation of(byte[] jpg) {
        int at = 2;
        while (at + 4 <= jpg.length && (jpg[at] & 0xFF) == 0xFF && (jpg[at + 1] & 0xFF) != START_OF_PICTURE) {
            int from = at + 4;
            int end = at + 2 + ((jpg[at + 2] & 0xFF) << 8 | jpg[at + 3] & 0xFF);
            if ((jpg[at + 1] & 0xFF) == APP1 && end <= jpg.length && end >= from + EXIF.length
                    && Arrays.equals(jpg, from, from + EXIF.length, EXIF, 0, EXIF.length)) {
                try {
                    return ExifUtils.getOrientationFromExif(Arrays.copyOfRange(jpg, from, end));
                } catch (RuntimeException e) {
                    return null; // broken EXIF says nothing about the picture
                }
            }
            at = end;
        }
        return null;
    }
}
