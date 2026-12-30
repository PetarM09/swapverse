package rs.swapverse.core.photo.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.zip.CRC32;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import rs.swapverse.core.common.exception.ApiException;

class PhotoReaderTest {
    @ParameterizedTest
    @ValueSource(ints = {Pictures.BEFORE_JFIF, Pictures.AFTER_JFIF})
    void turnedPhoneGivesAnUprightPicture(int exifPosition) {
        BufferedImage picture = PhotoReader.read(Pictures.withExif(Pictures.jpg(400, 300), exifPosition));

        assertThat(picture.getWidth()).isEqualTo(300);
        assertThat(picture.getHeight()).isEqualTo(400);
        // red was on the left, after a quarter turn clockwise it is on top
        assertThat(new Color(picture.getRGB(150, 50)).getRed()).isGreaterThan(200);
        assertThat(new Color(picture.getRGB(150, 350)).getBlue()).isGreaterThan(200);
    }

    @Test
    void brokenExifDoesNotSpoilThePicture() {
        byte[] file = Pictures.withExif(Pictures.jpg(400, 300), Pictures.AFTER_JFIF);
        Arrays.fill(file, Pictures.AFTER_JFIF + 10, Pictures.AFTER_JFIF + 40, (byte) 0x7F);

        assertThat(PhotoReader.read(file).getWidth()).isEqualTo(400);
    }

    @Test
    void bigPhotoIsReadSmaller() {
        BufferedImage picture = PhotoReader.read(Pictures.jpg(8000, 6000));

        assertThat(picture.getWidth()).isBetween(1600, 4000);
        assertThat((double) picture.getWidth() / picture.getHeight()).isBetween(1.33, 1.34);
    }

    @Test
    void refusesWhatIsNotAPhoto() {
        refuses("<svg onload='alert(1)'/>".getBytes(), "JPG ili PNG");
        refuses(new byte[0], "JPG ili PNG");
        refuses(Pictures.bytes(Pictures.picture(400, 300, BufferedImage.TYPE_INT_RGB), "gif"), "JPG ili PNG");
        refuses(Pictures.jpg(400, 199), "premala");
        refuses(Arrays.copyOf(Pictures.jpg(400, 300), 100), "oštećena");
        byte[] png = Pictures.bytes(Pictures.picture(400, 300, BufferedImage.TYPE_INT_RGB), "png");
        refuses(Arrays.copyOf(png, png.length / 2), "oštećena");
    }

    @Test
    void refusesASmallFileThatClaimsToBeHuge() throws IOException {
        refuses(pngHeader(50_000, 50_000), "megapiksela");
    }

    private static void refuses(byte[] file, String reason) {
        assertThatThrownBy(() -> PhotoReader.read(file)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.problem().getProperties().get("errors").toString()).contains("photo").contains(reason));
    }

    private static byte[] pngHeader(int width, int height) throws IOException {
        ByteArrayOutputStream chunk = new ByteArrayOutputStream();
        DataOutputStream header = new DataOutputStream(chunk);
        header.writeBytes("IHDR");
        header.writeInt(width);
        header.writeInt(height);
        header.write(new byte[] {8, 2, 0, 0, 0});
        CRC32 crc = new CRC32();
        crc.update(chunk.toByteArray());
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(png);
        out.write(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
        out.writeInt(13);
        out.write(chunk.toByteArray());
        out.writeInt((int) crc.getValue());
        return png.toByteArray();
    }
}
