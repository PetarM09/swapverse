package rs.swapverse.core.listing;

import static org.assertj.core.api.Assertions.assertThat;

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
import tools.jackson.databind.JsonNode;

class ListingSearchIT extends IntegrationTest {
    @LocalServerPort
    private int port;
    @Autowired
    private JdbcClient db;
    private int grbavica;
    private int beograd;
    private Owner luka;
    private Browser guest;
    /** In the title of every listing of one test, because the database is shared. */
    private String word;

    @BeforeEach
    void start() {
        grbavica = place("Novi Sad", "Grbavica");
        beograd = place("Beograd", "Beograd");
        luka = new Owner(port, "Luka", grbavica);
        guest = new Browser(port);
        word = "x" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void wordsAreFoundInTitleDescriptionAndCategoryWithoutAccents() {
        long bike = listing("Šareni bicikl", Map.of("description", "Đački, 100% ispravan"));
        long camera = listing("Olympus", Map.of("category", "analogni-fotoaparati"));

        assertThat(find("&q=" + word + "+sareni")).containsExactly(bike);
        assertThat(find("&q=" + word + "+DACKI")).containsExactly(bike);
        assertThat(find("&q=" + word + "+foto+video")).as("name of the group").containsExactly(camera);
        assertThat(find("&q=" + word + "+100%25")).containsExactly(bike);
        assertThat(find("&q=" + word + "+%25")).as("% is only a character").containsExactly(bike);
        assertThat(find("&q=" + word + "+sareni+olympus")).as("every word").isEmpty();
        assertThat(find("&q=" + word)).as("newest first").containsExactly(camera, bike);
    }

    @Test
    void filtersNarrowTheList() {
        long bike = listing("Bicikl", Map.of("valueMinor", 2_000_000, "condition", "USED"));
        long bmx = listing("BMX", Map.of("category", "bmx", "valueMinor", 1_700_000, "courier", true));
        long camera = listing("Olympus", Map.of("category", "analogni-fotoaparati", "valueMinor", 2_500_000, "condition", "NEW"));
        String all = "&q=" + word;

        assertThat(find(all + "&category=bicikli-i-sport")).containsExactly(bmx, bike);
        assertThat(find(all + "&category=bicikli")).containsExactly(bmx, bike);
        assertThat(find(all + "&category=bmx")).containsExactly(bmx);
        assertThat(find(all + "&minCondition=GOOD")).containsExactly(camera, bmx);
        assertThat(find(all + "&minCondition=DAMAGED")).hasSize(3);
        assertThat(find(all + "&minValue=2000000")).containsExactly(camera, bike);
        assertThat(find(all + "&maxValue=2000000")).containsExactly(bmx, bike);
        assertThat(find(all + "&courier=true")).containsExactly(bmx);
        db.sql("UPDATE listing SET published_at = now() - interval '3 days' WHERE id = ?").param(camera).update();
        assertThat(find(all + "&postedWithin=2")).containsExactly(bmx, bike);
        assertThat(find(all + "&size=2&page=1")).containsExactly(camera);
        assertThat(guest.get("/api/listings?size=2&page=1" + all).body().path("total").asInt()).isEqualTo(3);
    }

    @Test
    void distanceIsMeasuredFromAChosenOrFromMyPlace() {
        Owner ana = new Owner(port, "Ana", beograd);
        long near = listing("Bicikl", Map.of());
        long far = ana.published(word + " lampa", Map.of());
        long sent = ana.published(word + " knjiga", Map.of("courier", true));
        String all = "&q=" + word;

        assertThat(guest.get("/api/listings/" + near).body().path("distanceKm").isNull()).as("a guest").isTrue();
        assertThat(luka.browser.get("/api/listings/" + near).body().path("distanceKm").asDouble(-1)).isZero();
        double km = guest.get("/api/listings/" + far + "?near=" + grbavica).body().path("distanceKm").asDouble();
        assertThat(km).as("Novi Sad to Beograd").isBetween(65.0, 80.0);
        assertThat(luka.browser.get("/api/listings/" + far).body().path("distanceKm").asDouble()).isEqualTo(km);

        assertThat(find(all + "&maxKm=10&near=" + grbavica)).containsExactly(near);
        assertThat(find(all + "&maxKm=10&courier=true&near=" + grbavica)).containsExactly(sent, near);
        assertThat(find(all + "&maxKm=100&near=" + grbavica)).hasSize(3);
        assertThat(find(all + "&sort=NEAREST&near=" + grbavica)).containsExactly(near, sent, far);
        assertThat(find(all + "&sort=NEAREST&near=" + beograd)).containsExactly(sent, far, near);
        assertThat(Owner.fields(guest.get("/api/listings?maxKm=10"))).containsExactly("near");
        assertThat(Owner.fields(guest.get("/api/listings?sort=NEAREST"))).containsExactly("near");
        assertThat(luka.browser.get("/api/listings?sort=NEAREST").status()).isEqualTo(200);
    }

    @Test
    void wrongFiltersAreRefusedWithTheNameOfTheField() {
        for (String wrong : List.of("minCondition=FAIR", "minValue=-1", "maxValue=mnogo", "maxKm=0", "postedWithin=0", "sort=SMALLEST",
                "page=-1", "size=51", "category=ne-postoji", "category=%00", "near=999999", "q=%00")) {
            Answer answer = guest.get("/api/listings?" + wrong);
            assertThat(answer.status()).as(wrong).isEqualTo(422);
            assertThat(Owner.fields(answer)).as(wrong).containsExactly(wrong.substring(0, wrong.indexOf('=')));
            assertThat(answer.http().body()).as(wrong).doesNotContain("java");
        }
    }

    @Test
    void publicListingTellsOnlyThePartOfTownAndTheName() {
        long id = listing("Olympus", Map.of());

        JsonNode seen = guest.get("/api/listings/" + id).body();

        assertThat(seen.path("owner").propertyNames()).containsExactlyInAnyOrder("id", "firstName", "lastName");
        assertThat(seen.path("place").propertyNames()).containsExactlyInAnyOrder("id", "name", "city");
        assertThat(seen.path("place").path("name").asString()).isEqualTo("Grbavica");
        JsonNode card = guest.get("/api/listings?q=" + word).body().path("items").path(0);
        assertThat(card.path("photo").path("id")).isEqualTo(seen.path("photos").path(0).path("id"));
        assertThat(guest.download(card.path("photo").path("smallUrl").asString()).statusCode()).isEqualTo(200);
    }

    @Test
    void listingsOfASuspendedPersonDisappear() {
        long id = listing("Bicikl", Map.of());
        long before = listings("gradski-bicikli");

        db.sql("UPDATE app_user SET status = 'SUSPENDED' WHERE id = ?").param(luka.id).update();

        assertThat(find("&q=" + word)).isEmpty();
        assertThat(guest.get("/api/listings/" + id).status()).isEqualTo(404);
        assertThat(listings("gradski-bicikli")).isEqualTo(before - 1);
    }

    @Test
    void categoriesCountActiveListingsInThemAndBelow() {
        long group = listings("igre-i-knjige");
        long kind = listings("knjige");
        listing("Roman", Map.of("category", "romani"));
        long paused = listing("Udžbenik", Map.of("category", "strucne-knjige"));
        luka.browser.post(Owner.mine(paused) + "/pause", null);

        assertThat(listings("igre-i-knjige")).isEqualTo(group + 1);
        JsonNode books = guest.get("/api/categories/knjige").body();
        assertThat(books.path("listings").asLong()).isEqualTo(kind + 1);
        assertThat(books.path("path").valueStream().map(c -> c.path("slug").asString())).containsExactly("igre-i-knjige", "knjige");
        assertThat(books.path("children").size()).isEqualTo(4);
        assertThat(guest.get("/api/categories/ne-postoji").status()).isEqualTo(404);
        JsonNode tree = guest.get("/api/categories").body();
        assertThat(tree.size()).isEqualTo(8);
        assertThat(tree.path(0).path("name").asString()).isEqualTo("Bicikli i sport");
        // every kind has siblings to offer as related
        assertThat(tree.valueStream().flatMap(g -> g.path("children").valueStream()).map(k -> k.path("children").size()))
                .hasSize(38).allMatch(size -> size >= 2);
    }

    @Test
    void valueRangeNeedsFiveListings() {
        for (int i = 1; i <= 4; i++) {
            listing("Harmonika", Map.of("category", "dugmetare", "valueMinor", i * 1_000_000));
        }
        JsonNode few = guest.get("/api/listings/value-range?category=dugmetare").body();
        assertThat(few.path("listings").asInt()).isEqualTo(4);
        assertThat(few.path("lowMinor").isNull()).isTrue();

        listing("Harmonika", Map.of("category", "dugmetare", "valueMinor", 90_000_000));

        JsonNode range = guest.get("/api/listings/value-range?category=dugmetare").body();
        assertThat(List.of(range.path("minMinor").asLong(), range.path("lowMinor").asLong(), range.path("highMinor").asLong(),
                range.path("maxMinor").asLong())).containsExactly(1_000_000L, 2_000_000L, 4_000_000L, 90_000_000L);
        assertThat(guest.get("/api/listings/value-range?category=ne-postoji").status()).isEqualTo(422);
    }

    private long listing(String title, Map<String, Object> other) {
        return luka.published(word + " " + title, other);
    }

    private List<Long> find(String filter) {
        Answer answer = guest.get("/api/listings?" + filter.substring(1));
        assertThat(answer.status()).as(answer.http().body()).isEqualTo(200);
        return answer.body().path("items").valueStream().map(l -> l.path("id").asLong()).toList();
    }

    private long listings(String category) {
        return guest.get("/api/categories/" + category).body().path("listings").asLong();
    }

    private int place(String city, String name) {
        return db.sql("SELECT id FROM place WHERE city = ? AND name = ?").params(city, name).query(Integer.class).single();
    }
}
