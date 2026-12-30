package rs.swapverse.core.preference;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.LongStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import rs.swapverse.core.Browser.Answer;
import rs.swapverse.core.IntegrationTest;
import rs.swapverse.core.listing.Owner;
import tools.jackson.databind.JsonNode;

/** Mila from Grbavica has a bike of 22,000 din and wants things that belong to Luka. */
class WishesIT extends IntegrationTest {
    @LocalServerPort
    private int port;
    @Autowired
    private JdbcClient db;
    private Owner mila;
    private Owner luka;
    private long bike;
    private long camera;

    @BeforeEach
    void start() {
        mila = new Owner(port, "Mila", place("Novi Sad", "Grbavica"));
        luka = new Owner(port, "Luka", place("Novi Sad", "Petrovaradin"));
        bike = mila.published("Bicikl", Map.of());
        camera = luka.published("Olympus", Map.of("category", "analogni-fotoaparati", "valueMinor", 2_500_000));
    }

    @Test
    void wishStaysWhenOtherPreferencesChange() {
        assertThat(wish(camera, bike).status()).as("outside the wanted categories").isEqualTo(204);
        assertThat(wish(camera, bike).status()).as("again").isEqualTo(204);
        assertThat(version(bike)).as("only one new version").isEqualTo(2);
        assertThat(mila.want(bike, Map.of("basedOn", 2, "maxDistanceKm", 15)).body().path("version").asInt()).isEqualTo(3);

        JsonNode wishes = mila.browser.get("/api/me/wishes").body();
        assertThat(wishes.size()).isEqualTo(1);
        assertThat(wishes.path(0).path("wanted").path("title").asString()).isEqualTo("Olympus");
        assertThat(wishes.path(0).path("wanted").path("ownerFirstName").asString()).isEqualTo("Luka");
        assertThat(wishes.path(0).path("wanted").path("distanceKm").asDouble()).isBetween(1.0, 10.0);
        assertThat(wishes.path(0).path("listingId").asLong()).isEqualTo(bike);
        assertThat(wishes.path(0).path("state").asString()).isEqualTo("WAITING");

        assertThat(mila.browser.delete(Owner.mine(bike) + "/wishes/" + camera).status()).isEqualTo(204);
        assertThat(mila.browser.delete(Owner.mine(bike) + "/wishes/" + camera).status()).as("again").isEqualTo(204);
        assertThat(mila.browser.get("/api/me/wishes").body().isEmpty()).isTrue();
        assertThat(version(bike)).isEqualTo(4);
    }

    @Test
    void optionsSayWhatIsInTheWay() {
        long cheap = mila.published("Lampa", Map.of("valueMinor", 700_000));
        long costly = mila.published("Laptop", Map.of("valueMinor", 9_000_000));
        long near = mila.published("Roleri", Map.of("valueMinor", 2_500_000));
        long sent = mila.published("Sat", Map.of("valueMinor", 2_500_000, "courier", true));
        long paused = mila.published("Knjiga", Map.of("valueMinor", 2_500_000));
        mila.want(near, Map.of("basedOn", 1, "maxDistanceKm", 1));
        mila.want(sent, Map.of("basedOn", 1, "maxDistanceKm", 1));
        mila.browser.post(Owner.mine(paused) + "/pause", null);
        mila.draft();

        JsonNode options = mila.browser.get("/api/me/wishes/options?listing=" + camera).body();

        assertThat(options.valueStream().map(o -> o.path("listingId").asLong())).containsExactly(paused, sent, near, costly, cheap, bike);
        assertThat(blocked(options, bike)).isNull();
        assertThat(option(options, bike).path("netCashMinor").asLong()).as("Mila pays").isEqualTo(300_000);
        assertThat(blocked(options, cheap)).isEqualTo("PAY_LIMIT");
        assertThat(option(options, cheap).path("limit").asLong()).isEqualTo(500_000);
        assertThat(blocked(options, costly)).isEqualTo("RECEIVE_LIMIT");
        assertThat(blocked(options, near)).isEqualTo("DISTANCE");
        assertThat(option(options, near).path("limit").asInt()).isEqualTo(1);
        assertThat(blocked(options, sent)).as("Luka does not send").isEqualTo("DISTANCE");
        assertThat(blocked(options, paused)).isEqualTo("PAUSED");

        long posted = luka.published("Leica", Map.of("valueMinor", 2_500_000, "courier", true));
        assertThat(blocked(mila.browser.get("/api/me/wishes/options?listing=" + posted).body(), sent)).as("both send").isNull();
    }

    @Test
    void allOfThemGetTheWishOrNone() {
        long cheap = mila.published("Lampa", Map.of("valueMinor", 700_000));

        Answer refused = wish(camera, bike, cheap);

        assertThat(refused.code()).isEqualTo("WISH_BLOCKED");
        assertThat(refused.body().path("reason").asString()).isEqualTo("PAY_LIMIT");
        assertThat(refused.body().path("listingId").asLong()).isEqualTo(cheap);
        assertThat(version(bike)).as("not changed either").isEqualTo(1);
    }

    @Test
    void draftCanHaveAWishBeforeAnythingElse() {
        long draft = mila.draft();

        assertThat(wish(camera, draft).status()).isEqualTo(204);

        assertThat(mila.browser.get("/api/me/wishes").body().path(0).path("state").asString()).isEqualTo("DRAFT");
        assertThat(mila.want(draft, Map.of()).status()).isEqualTo(200);
        assertThat(mila.browser.get("/api/me/wishes").body().size()).as("kept").isEqualTo(1);
        assertThat(mila.browser.delete(Owner.mine(draft)).status()).isEqualTo(204);
        assertThat(mila.browser.get("/api/me/wishes").body().isEmpty()).isTrue();
    }

    @Test
    void stateFollowsBothListings() {
        wish(camera, bike);

        mila.browser.post(Owner.mine(bike) + "/pause", null);
        assertThat(state()).isEqualTo("PAUSED");
        mila.browser.post(Owner.mine(bike) + "/resume", null);
        luka.browser.post(Owner.mine(camera) + "/withdraw", null);
        assertThat(state()).isEqualTo("GONE");
    }

    @Test
    void onlyPublicListingsOfOthersCanBeWanted() {
        long hidden = luka.draft();
        long other = mila.published("Roleri", Map.of());

        assertThat(wish(hidden, bike).status()).isEqualTo(404);
        assertThat(wish(other, bike).status()).as("my own").isEqualTo(404);
        assertThat(wish(bike, camera).status()).as("not mine to give").isEqualTo(404);
        assertThat(mila.browser.get("/api/me/wishes/options?listing=" + hidden).status()).isEqualTo(404);
        assertThat(mila.browser.post("/api/me/wishes", Map.of("wantedId", camera, "listingIds", List.of())).status()).isEqualTo(422);
        assertThat(luka.browser.delete(Owner.mine(bike) + "/wishes/" + camera).status()).isEqualTo(404);
    }

    @Test
    void peopleWhoWantEachOthersListingsAtOnceDoNotBlockEachOther() throws Exception {
        List<Callable<Answer>> tasks = List.of(() -> wish(camera, bike),
                () -> luka.browser.post("/api/me/wishes", Map.of("wantedId", bike, "listingIds", List.of(camera))));
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            for (int i = 0; i < 10; i++) {
                for (Future<Answer> answer : pool.invokeAll(tasks)) {
                    assertThat(answer.get().status()).isEqualTo(204);
                }
                mila.browser.delete(Owner.mine(bike) + "/wishes/" + camera);
                luka.browser.delete(Owner.mine(camera) + "/wishes/" + bike);
            }
        }
    }

    private Answer wish(long wanted, long... mine) {
        return mila.browser.post("/api/me/wishes", Map.of("wantedId", wanted, "listingIds", LongStream.of(mine).boxed().toList()));
    }

    private int version(long listing) {
        return mila.browser.get(Owner.mine(listing) + "/preferences").body().path("version").asInt();
    }

    private String state() {
        return mila.browser.get("/api/me/wishes").body().path(0).path("state").asString();
    }

    private static JsonNode option(JsonNode options, long listing) {
        return options.valueStream().filter(o -> o.path("listingId").asLong() == listing).findFirst().orElseThrow();
    }

    private static String blocked(JsonNode options, long listing) {
        return option(options, listing).path("blocked").asString(null);
    }

    private int place(String city, String name) {
        return db.sql("SELECT id FROM place WHERE city = ? AND name = ?").params(city, name).query(Integer.class).single();
    }
}
