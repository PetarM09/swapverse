package rs.swapverse.core.photo.storage;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import net.coobird.thumbnailator.util.exif.ExifFilterUtils;
import net.coobird.thumbnailator.util.exif.Orientation;
import rs.swapverse.core.common.exception.ApiException;
import rs.swapverse.core.common.exception.ValidationException;
import rs.swapverse.core.photo.domain.PhotoSize;

/** Turns uploaded bytes into an upright picture. The type is read from the bytes, not from what the browser says. */
public final class PhotoReader {
    private static final Set<String> TYPES = Set.of("JPEG", "png");
    /** Phones make up to 50 megapixels; a small file can claim far more and fill the memory. */
    private static final long MAX_PIXELS = 60_000_000;
    private static final int MIN_SIDE = 200;

    private PhotoReader() {}

    public static BufferedImage read(byte[] bytes) {
        try (ImageInputStream in = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                throw invalid("Slika mora da bude JPG ili PNG");
            }
            ImageReader reader = readers.next();
            try {
                if (!TYPES.contains(reader.getFormatName())) {
                    throw invalid("Slika mora da bude JPG ili PNG");
                }
                reader.setInput(in, true, false);
                return upright(read(reader), ExifOrientation.of(bytes));
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException | IndexOutOfBoundsException e) {
            throw invalid("Slika je oštećena, probaj drugu"); // what the JDK throws for broken files
        }
    }

    private static BufferedImage read(ImageReader reader) throws IOException {
        int width = reader.getWidth(0);
        int height = reader.getHeight(0);
        if (Math.min(width, height) < MIN_SIDE) {
            throw invalid("Slika je premala, najmanje je 200 puta 200 tačaka");
        }
        if ((long) width * height > MAX_PIXELS) {
            throw invalid("Slika ima previše tačaka, najviše je 60 megapiksela");
        }
        // skipping pixels while reading keeps a big photo from taking 200 MB
        int step = Math.max(1, Math.max(width, height) / (2 * PhotoSize.LARGE.longerSide));
        ImageReadParam param = reader.getDefaultReadParam();
        param.setSourceSubsampling(step, step, 0, 0);
        return reader.read(0, param);
    }

    private static BufferedImage upright(BufferedImage picture, Orientation orientation) {
        return orientation == null ? picture : ExifFilterUtils.getFilterForOrientation(orientation).apply(picture);
    }

    private static ApiException invalid(String message) {
        return new ValidationException("photo", message);
    }
}
