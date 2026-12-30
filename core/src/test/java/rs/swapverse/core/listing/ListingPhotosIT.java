package rs.swapverse.core.listing;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import rs.swapverse.core.Browser;
import rs.swapverse.core.Browser.Answer;
import rs.swapverse.core.IntegrationTest;
import rs.swapverse.core.photo.PhotoCleanup;
import rs.swapverse.core.photo.storage.Pictures;

class ListingPhotosIT extends IntegrationTest {
    private static final int MB = 1024 * 1024;

    @LocalServerPort
    private int port;
    @Autowired
    private JdbcClient db;
    @Autowired
    private PhotoCleanup cleanup;
    private Owner mila;
    private long listing;

    @BeforeEach
    void newDraft() {
        mila = new Owner(port, "Mila", db.sql("SELECT min(id) FROM place").query(Integer.class).single());
        listing = mila.draft();
    }

    @Test
    void photoIsServedInTwoSizesWithoutWhatTheCameraWrote() {
        Answer uploaded = upload(Pictures.jpgFromAPhone(2400, 1800));
        assertThat(uploaded.status()).as(uploaded.http().body()).isEqualTo(201);

        Browser guest = new Browser(port);
        HttpResponse<byte[]> large = guest.download(uploaded.body().path("url").asString());
        HttpResponse<byte[]> small = guest.download(uploaded.body().path("smallUrl").asString());

        assertThat(large.headers().firstValue("Content-Type")).contains("image/jpeg");
        assertThat(large.headers().firstValue("Cache-Control").orElseThrow()).contains("immutable").contains("private");
        assertThat(large.headers().firstValue("X-Content-Type-Options")).contains("nosniff");
        assertThat(Pictures.size(large.body())).as("upright").isEqualTo("1200x1600");
        assertThat(Pictures.size(small.body())).isEqualTo("360x480");
        assertThat(new String(large.body(), StandardCharsets.ISO_8859_1)).doesNotContain("Exif").doesNotContain(Pictures.SECRET);
    }

    @Test
    void smallPhotoIsNotEnlargedAndTransparencyBecomesWhite() {
        String url = upload(Pictures.transparentPng(300, 240)).body().path("url").asString();

        byte[] picture = new Browser(port).download(url).body();

        assertThat(Pictures.size(picture)).isEqualTo("300x240");
        assertThat(Pictures.colorInTheMiddle(picture)).isEqualTo("ffffff");
    }

    @Test
    void wrongFilesAreRefused() {
        assertThat(Owner.fields(upload("<svg/>".getBytes(StandardCharsets.UTF_8)))).containsExactly("photo");
        assertThat(upload(new byte[10 * MB + 1]).code()).isEqualTo("PHOTO_TOO_LARGE");
        assertThat(upload(new byte[40 * MB]).code()).isEqualTo("PHOTO_TOO_LARGE");
        assertThat(mila.browser.upload(Owner.mine(listing) + "/images", "file", "a.jpg", Pictures.jpg(300, 300)).status()).isEqualTo(400);
        assertThat(new Browser(port).get("/api/photos/" + UUID.randomUUID()).status()).isEqualTo(404);
        assertThat(new Browser(port).download("/api/photos/..%2f..%2fetc").statusCode()).isEqualTo(400);
        assertThat(files()).isEmpty();
    }

    @Test
    void deletedDraftTakesItsPhotosAlong() {
        mila.browser.patch(Owner.mine(listing), Map.of("photos", List.of(mila.photo(listing))));
        List<Path> files = files();
        assertThat(files).hasSize(2).allMatch(Files::exists);

        assertThat(mila.browser.delete(Owner.mine(listing)).status()).isEqualTo(204);

        assertThat(files).noneMatch(Files::exists);
        assertThat(mila.browser.get(Owner.mine(listing)).status()).isEqualTo(404);
    }

    @Test
    void onlyOldPhotosThatAreNowhereAreCleanedUp() {
        String unused = mila.photo(listing);
        String onDraft = mila.photo(listing);
        mila.browser.patch(Owner.mine(listing), Map.of("photos", List.of(onDraft)));
        long published = mila.published("Bicikl", Map.of());
        db.sql("UPDATE photo SET created_at = now() - interval '2 days' WHERE listing_id IN (?, ?)")
                .params(listing, published).update();
        String justUploaded = mila.photo(listing);

        cleanup.run();

        assertThat(status(unused)).isEqualTo(404);
        assertThat(status(onDraft)).isEqualTo(200);
        assertThat(status(justUploaded)).isEqualTo(200);
        assertThat(new Browser(port).get("/api/listings/" + published).body().path("photos").size()).isEqualTo(1);
        assertThat(db.sql("SELECT count(*) FROM photo WHERE listing_id = ?").param(published).query(Integer.class).single()).isEqualTo(1);
    }

    @Test
    void uploadsWithoutSavingAreLimited() {
        for (int i = 0; i < 16; i++) {
            mila.photo(listing);
        }
        assertThat(upload(Pictures.jpg(300, 300)).code()).isEqualTo("TOO_MANY_PHOTOS");
    }

    private Answer upload(byte[] file) {
        return mila.browser.upload(Owner.mine(listing) + "/images", "photo", "slika.jpg", file);
    }

    private int status(String photo) {
        return new Browser(port).download("/api/photos/" + photo).statusCode();
    }

    private List<Path> files() {
        return db.sql("SELECT id FROM photo WHERE listing_id = ?").param(listing).query(UUID.class).stream()
                .flatMap(id -> List.of("large", "small").stream().map(size -> Path.of("target/photos", id + "-" + size + ".jpg")))
                .toList();
    }
}
