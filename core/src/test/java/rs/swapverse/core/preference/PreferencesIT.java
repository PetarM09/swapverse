package rs.swapverse.core.preference;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import rs.swapverse.core.Browser;
import rs.swapverse.core.Browser.Answer;
import rs.swapverse.core.IntegrationTest;
import rs.swapverse.core.listing.Owner;
import tools.jackson.databind.JsonNode;

class PreferencesIT extends IntegrationTest {
    @LocalServerPort
    private int port;
    @Autowired
    private JdbcClient db;
    private int place;
    private Owner mila;

    @BeforeEach
    void newOwner() {
        place = db.sql("SELECT id FROM place WHERE city = 'Novi Sad' AND name = 'Grbavica'").query(Integer.class).single();
        mila = new Owner(port, "Mila", place);
    }

    @Test
    void newDraftStartsWithTheDistanceFromTheProfile() {
        mila.browser.patch("/api/me/profile", Map.of("maxDistanceKm", 12));

        JsonNode wants = get(mila.draft());

        assertThat(wants.path("version").isNull()).isTrue();
        assertThat(wants.path("categories").isEmpty()).isTrue();
        assertThat(wants.path("minCondition").asString()).isEqualTo("GOOD");
        assertThat(wants.path("maxPayMinor").asLong(-1)).isZero();
        assertThat(wants.path("maxReceiveMinor").isNull()).as("no limit").isTrue();
        assertThat(wants.path("maxDistanceKm").asInt()).isEqualTo(12);
    }

    @Test
    void draftKeepsOneVersionAndAPublishedListingGetsANewOne() {
        long id = mila.draft();
        assertThat(mila.want(id, Map.of("categories", List.of())).status()).as("a draft may be unfinished").isEqualTo(200);
        assertThat(mila.want(id, Map.of("categories", List.of("bmx", "akusticne-gitare"))).body().path("version").asInt()).isEqualTo(1);
        mila.browser.patch(Owner.mine(id), mila.content(id, "Bicikl"));
        Answer published = mila.browser.post(Owner.mine(id) + "/publish", null);
        assertThat(published.status()).as(published.http().body()).isEqualTo(200);
        assertThat(published.body().path("wants").path("version").asInt()).isEqualTo(1);

        Map<String, Object> change = new HashMap<>(Map.of("basedOn", 1, "categories", List.of("bmx"), "minCondition", "NEW"));
        change.put("maxReceiveMinor", null);
        Answer second = mila.want(id, change);

        assertThat(second.status()).as(second.http().body()).isEqualTo(200);
        assertThat(second.body().path("version").asInt()).isEqualTo(2);
        assertThat(slugs(get(id))).containsExactly("bmx");
        assertThat(get(id).path("maxReceiveMinor").isNull()).isTrue();
        assertThat(mila.want(id, change).code()).as("made from version 1").isEqualTo("LISTING_CHANGED");
        change.put("basedOn", 2);
        assertThat(mila.want(id, change).body().path("version").asInt()).as("nothing differs").isEqualTo(2);
        assertThat(db.sql("SELECT count(*) FROM preference_rule WHERE listing_id = ? AND preference_version = 1").param(id)
                .query(Integer.class).single()).as("the old version is kept").isEqualTo(2);
    }

    @Test
    void everybodySeesWhatTheOwnerWants() {
        long id = mila.published("Bicikl za gitaru", Map.of());
        Browser guest = new Browser(port);

        JsonNode listing = guest.get("/api/listings/" + id).body();
        assertThat(slugs(listing.path("wants"))).containsExactly("akusticne-gitare");
        assertThat(listing.path("wants").path("maxPayMinor").asLong()).isEqualTo(500_000);
        JsonNode card = guest.get("/api/listings?size=50").body().path("items").valueStream()
                .filter(l -> l.path("id").asLong() == id).findFirst().orElseThrow();
        assertThat(card.path("wants").path(0).path("name").asString()).isEqualTo("Akustične gitare");
    }

    @Test
    void wrongPreferencesAreRefusedWithTheNameOfTheField() {
        long id = mila.draft();

        refused(id, "categories", List.of("gitare")); // a kind, not a precise category
        refused(id, "categories", List.of("bmx", "ne-postoji"));
        refused(id, "maxPayMinor", -100);
        refused(id, "maxPayMinor", 150); // half a dinar
        refused(id, "maxReceiveMinor", 10_000_000_100L);
        refused(id, "maxDistanceKm", 0);
        refused(id, "maxDistanceKm", 21);
        assertThat(mila.browser.put(Owner.mine(id) + "/preferences", Map.of()).status()).isEqualTo(422);
        assertThat(get(id).path("version").isNull()).as("nothing was saved").isTrue();

        long published = mila.published("Bicikl", Map.of());
        assertThat(Owner.fields(mila.want(published, Map.of("basedOn", 1, "categories", List.of())))).containsExactly("categories");
    }

    @Test
    void onlyTheOwnerChangesThemAndOnlyWhileTheListingIsOpen() {
        long id = mila.published("Bicikl", Map.of());
        Owner stranger = new Owner(port, "Vuk", place);

        assertThat(stranger.browser.get(Owner.mine(id) + "/preferences").status()).isEqualTo(404);
        assertThat(stranger.want(id, Map.of("basedOn", 1)).status()).isEqualTo(404);
        mila.browser.post(Owner.mine(id) + "/withdraw", null);
        assertThat(mila.want(id, Map.of("basedOn", 1, "maxDistanceKm", 3)).code()).isEqualTo("LISTING_CHANGED");
        assertThat(get(id).path("maxDistanceKm").asInt()).isEqualTo(20);
    }

    @Test
    void deletedDraftTakesItsPreferencesAlong() {
        long id = mila.draft();
        mila.want(id, Map.of());

        assertThat(mila.browser.delete(Owner.mine(id)).status()).isEqualTo(204);

        assertThat(db.sql("SELECT count(*) FROM preference_set WHERE listing_id = ?").param(id).query(Integer.class).single()).isZero();
    }

    private JsonNode get(long id) {
        return mila.browser.get(Owner.mine(id) + "/preferences").body();
    }

    private void refused(long id, String field, Object value) {
        Answer answer = mila.want(id, Map.of(field, value));
        assertThat(answer.status()).as(field + " " + answer.http().body()).isEqualTo(422);
        assertThat(Owner.fields(answer)).containsExactly(field);
    }

    private static List<String> slugs(JsonNode wants) {
        return wants.path("categories").valueStream().map(c -> c.path("slug").asString()).toList();
    }
}
