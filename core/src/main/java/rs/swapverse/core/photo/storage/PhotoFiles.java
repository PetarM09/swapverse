package rs.swapverse.core.photo.storage;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import rs.swapverse.core.photo.domain.PhotoSize;

/** The pictures on the disk, a JPG for each size. */
@Component
public class PhotoFiles {
    private static final double QUALITY = 0.85;

    private final Path directory;

    public PhotoFiles(@Value("${photos.directory}") Path directory) throws IOException {
        this.directory = Files.createDirectories(directory.toAbsolutePath());
    }

    /** Writes only the picture, so where and when it was taken is not kept. */
    public void save(UUID id, BufferedImage picture) {
        try {
            for (PhotoSize size : PhotoSize.values()) {
                write(file(id, size), scaled(picture, size));
            }
        } catch (IOException e) {
            delete(id);
            throw new UncheckedIOException(e);
        }
    }

    public Optional<Resource> find(UUID id, PhotoSize size) {
        Path file = file(id, size);
        return Files.isRegularFile(file) ? Optional.of(new FileSystemResource(file)) : Optional.empty();
    }

    public void delete(UUID id) {
        try {
            for (PhotoSize size : PhotoSize.values()) {
                Files.deleteIfExists(file(id, size));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Under another name first, so nobody can get half of a picture. */
    private void write(Path file, BufferedImage picture) throws IOException {
        Path part = Files.createTempFile(directory, "upload-", ".part");
        try {
            try (var out = Files.newOutputStream(part)) {
                Thumbnails.of(picture).scale(1).outputFormat("jpg").outputQuality(QUALITY).toOutputStream(out);
            }
            Files.move(part, file, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(part);
        }
    }

    /** Transparent parts become white. */
    private static BufferedImage scaled(BufferedImage picture, PhotoSize size) throws IOException {
        double scale = Math.min(1, (double) size.longerSide / Math.max(picture.getWidth(), picture.getHeight()));
        BufferedImage small = scale == 1 ? picture : Thumbnails.of(picture).scale(scale).asBufferedImage();
        BufferedImage opaque = new BufferedImage(small.getWidth(), small.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D canvas = opaque.createGraphics();
        canvas.drawImage(small, 0, 0, Color.WHITE, null);
        canvas.dispose();
        return opaque;
    }

    private Path file(UUID id, PhotoSize size) {
        return directory.resolve(id + "-" + size.name().toLowerCase(Locale.ROOT) + ".jpg");
    }
}
