package rs.swapverse.core.listing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import rs.swapverse.core.Browser;
import rs.swapverse.core.Browser.Answer;
import rs.swapverse.core.IntegrationTest;
import tools.jackson.databind.JsonNode;

class MyListingsIT extends IntegrationTest {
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
    void draftIsFilledStepByStepAndThenPublished() {
        long id = mila.draft();
        String photo = mila.photo(id);
        String mine = Owner.mine(id);

        Answer empty = mila.browser.post(mine + "/publish", null);
        assertThat(empty.status()).isEqualTo(422);
        assertThat(Owner.fields(empty)).containsExactly("photos", "title", "category", "description", "condition", "valueMinor", "categories");

        mila.browser.patch(mine, Map.of("title", "  Gradski bicikl ", "category", "gradski-bicikli", "photos", List.of(photo)));
        Answer draft = mila.browser.patch(mine, Map.of("description", "Nove gume", "condition", "GOOD", "valueMinor", 2_200_000));
        assertThat(draft.status()).isEqualTo(200);
        assertThat(draft.body().path("title").asString()).as("from the step before").isEqualTo("Gradski bicikl");
        assertThat(draft.body().path("version").isNull()).isTrue();
        assertThat(draft.body().path("category").valueStream().map(c -> c.path("name").asString()))
                .containsExactly("Bicikli i sport", "Bicikli", "Gradski bicikli");
        assertThat(new Browser(port).get("/api/listings/" + id).status()).as("a draft is not public").isEqualTo(404);

        assertThat(Owner.fields(mila.browser.post(mine + "/publish", null))).as("nothing is wanted yet").containsExactly("categories");
        mila.want(id, Map.of());

        Answer published = mila.browser.post(mine + "/publish", null);
        assertThat(published.status()).isEqualTo(200);
        assertThat(published.body().path("status").asString()).isEqualTo("ACTIVE");
        assertThat(published.body().path("version").asInt()).isEqualTo(1);
        assertThat(published.body().path("title").asString()).isEqualTo("Gradski bicikl");
        assertThat(published.body().path("photos").path(0).path("id").asString()).isEqualTo(photo);
        assertThat(new Browser(port).get("/api/listings/" + id).status()).isEqualTo(200);
        assertThat(mila.browser.post(mine + "/publish", null).code()).as("again").isEqualTo("LISTING_CHANGED");
        assertThat(mila.browser.patch(mine, Map.of("title", "Drugi")).code()).as("no longer a draft").isEqualTo("LISTING_CHANGED");
    }

    @Test
    void ownerWithoutAPlaceCannotPublish() {
        Owner newcomer = new Owner(port, "Luka", null);
        long id = newcomer.draft();
        newcomer.browser.patch(Owner.mine(id), newcomer.content(id, "Bicikl"));
        newcomer.want(id, Map.of());

        assertThat(Owner.fields(newcomer.browser.post(Owner.mine(id) + "/publish", null))).containsExactly("place");
    }

    @Test
    void wrongDataIsRefusedWithTheNameOfTheField() {
        long id = mila.draft();
        String photo = mila.photo(id);
        String strangersPhoto = mila.photo(mila.draft());

        refused(id, "title", "a".repeat(71));
        refused(id, "title", "dva\nreda");
        refused(id, "description", "a".repeat(2001));
        refused(id, "category", "bicikli"); // a kind, not a precise category
        refused(id, "category", "ne-postoji");
        refused(id, "category", "\u0000");
        refused(id, "valueMinor", 0);
        refused(id, "valueMinor", 150); // half a dinar
        refused(id, "valueMinor", 10_000_000_100L);
        refused(id, "photos", List.of(photo, photo));
        refused(id, "photos", List.of(strangersPhoto));
        assertThat(mila.browser.patch(Owner.mine(id), Map.of("condition", "FAIR")).status()).isEqualTo(400);
        assertThat(mila.browser.patch(Owner.mine(id), Map.of("photos", List.of("../../etc/passwd"))).status()).isEqualTo(400);
        assertThat(mila.browser.get(Owner.mine(id)).body().path("title").asString()).as("nothing was saved").isEmpty();
    }

    @Test
    void changeMakesANewVersionAndKeepsTheOldOne() {
        long id = mila.published("Polaroid 636", Map.of("valueMinor", 900_000));
        String versions = Owner.mine(id) + "/versions";
        Map<String, Object> change = asItIs(id);
        String oldPhoto = photos(change).getFirst();
        String newPhoto = mila.photo(id);
        change.putAll(Map.of("valueMinor", 800_000, "photos", List.of(newPhoto, oldPhoto)));

        Answer second = mila.browser.post(versions, change);

        assertThat(second.status()).as(second.http().body()).isEqualTo(200);
        assertThat(second.body().path("version").asInt()).isEqualTo(2);
        JsonNode all = mila.browser.get(versions).body();
        assertThat(all.valueStream().map(v -> v.path("version").asInt())).containsExactly(2, 1);
        assertThat(all.valueStream().map(v -> v.path("valueMinor").asLong())).containsExactly(800_000L, 900_000L);
        assertThat(all.path(0).path("photos").valueStream().map(p -> p.path("id").asString())).containsExactly(newPhoto, oldPhoto);
        assertThat(all.path(1).path("photos").valueStream().map(p -> p.path("id").asString())).containsExactly(oldPhoto);
        JsonNode seen = new Browser(port).get("/api/listings/" + id).body();
        assertThat(seen.path("valueMinor").asLong()).isEqualTo(800_000);
        assertThat(seen.path("photos").path(0).path("id").asString()).isEqualTo(newPhoto);

        assertThat(mila.browser.post(versions, change).code()).as("made from version 1").isEqualTo("LISTING_CHANGED");
        assertThat(mila.browser.post(versions, asItIs(id)).body().path("version").asInt()).as("nothing differs").isEqualTo(2);
        change.put("basedOn", 2);
        change.remove("title");
        assertThat(Owner.fields(mila.browser.post(versions, change))).containsExactly("title");
    }

    @Test
    void onlyOneOfManyChangesAtOnceWins() throws Exception {
        long id = mila.published("Bicikl", Map.of());
        List<Callable<Answer>> tasks = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            Map<String, Object> change = asItIs(id);
            change.put("valueMinor", 1_000_000 + i * 100);
            tasks.add(() -> mila.browser.post(Owner.mine(id) + "/versions", change));
        }

        assertThat(atOnce(tasks)).extracting(Answer::status).containsOnly(200, 409).containsOnlyOnce(200);
        assertThat(mila.browser.get(Owner.mine(id) + "/versions").body().size()).isEqualTo(2);
    }

    @Test
    void draftIsPublishedOnce() throws Exception {
        long id = mila.draft();
        mila.browser.patch(Owner.mine(id), mila.content(id, "Bicikl"));
        mila.want(id, Map.of());

        List<Answer> answers = atOnce(Collections.nCopies(8, () -> mila.browser.post(Owner.mine(id) + "/publish", null)));

        assertThat(answers).extracting(Answer::status).containsOnly(200, 409).containsOnlyOnce(200);
    }

    @Test
    void eachStatusAllowsOnlyItsActions() {
        long id = mila.published("Roleri", Map.of());
        String published = mila.browser.get(Owner.mine(id)).body().path("publishedAt").asString();

        act(id, "resume", 409);
        assertThat(mila.browser.delete(Owner.mine(id)).status()).as("not a draft").isEqualTo(409);
        assertThat(act(id, "pause", 200).path("status").asString()).isEqualTo("PAUSED");
        assertThat(new Browser(port).get("/api/listings/" + id).status()).as("paused is not public").isEqualTo(404);
        act(id, "pause", 409);
        Map<String, Object> change = asItIs(id);
        change.put("title", "Roleri, broj 40");
        assertThat(mila.browser.post(Owner.mine(id) + "/versions", change).body().path("status").asString())
                .as("a change does not bring it back").isEqualTo("PAUSED");
        JsonNode resumed = act(id, "resume", 200);
        assertThat(resumed.path("status").asString()).isEqualTo("ACTIVE");
        assertThat(resumed.path("publishedAt").asString()).as("not new again").isEqualTo(published);
        assertThat(act(id, "withdraw", 200).path("status").asString()).isEqualTo("WITHDRAWN");
        for (String action : List.of("publish", "pause", "resume", "withdraw")) {
            act(id, action, 409);
        }
        assertThat(mila.browser.post(Owner.mine(id) + "/versions", asItIs(id)).status()).isEqualTo(409);
        assertThat(mila.browser.upload(Owner.mine(id) + "/images", "photo", "a.jpg", new byte[10]).status()).isEqualTo(409);

        db.sql("UPDATE listing SET status = 'RESERVED' WHERE id = ?").param(id).update();
        for (String action : List.of("publish", "pause", "resume", "withdraw")) {
            act(id, action, 409);
        }
        assertThat(new Browser(port).get("/api/listings/" + id).status()).as("its circle looks at it").isEqualTo(200);
    }

    @Test
    void somebodyElsesListingIsNotFoundAndStaysTheSame() {
        Owner stranger = new Owner(port, "Vuk", place);
        long published = mila.published("Bicikl", Map.of());
        long draft = mila.draft();
        Map<String, Object> change = asItIs(published);
        change.put("title", "Ukraden");

        for (long id : List.of(published, draft, 999_999_999L)) {
            String theirs = Owner.mine(id);
            List<Answer> answers = new ArrayList<>(List.of(stranger.browser.get(theirs), stranger.browser.delete(theirs),
                    stranger.browser.get(theirs + "/versions"), stranger.browser.patch(theirs, Map.of("title", "Ukraden")),
                    stranger.browser.post(theirs + "/versions", change),
                    stranger.browser.upload(theirs + "/images", "photo", "a.jpg", new byte[10])));
            for (String action : List.of("publish", "pause", "resume", "withdraw")) {
                answers.add(stranger.browser.post(theirs + "/" + action, null));
            }
            assertThat(answers).extracting(Answer::status).containsOnly(404);
            assertThat(answers).extracting(Answer::code).containsOnly("NOT_FOUND");
            assertThat(new Browser(port).get(theirs).code()).isEqualTo("NOT_SIGNED_IN");
        }
        assertThat(mila.browser.get(Owner.mine(published)).body().path("title").asString()).isEqualTo("Bicikl");
        assertThat(stranger.browser.get("/api/me/listings").body().path("total").asInt()).isZero();
    }

    @Test
    void myListingsAreCountedByStatus() {
        long bike = mila.published("Bicikl", Map.of());
        long skates = mila.published("Roleri", Map.of());
        long draft = mila.draft();
        act(skates, "pause", 200);

        JsonNode all = mila.browser.get("/api/me/listings").body();
        assertThat(ids(all)).containsExactly(draft, skates, bike);
        assertThat(all.path("counts").path("ACTIVE").asInt()).isEqualTo(1);
        assertThat(all.path("counts").path("TRADED").asInt(-1)).isZero();
        JsonNode some = mila.browser.get("/api/me/listings?status=DRAFT&status=PAUSED&size=1&page=1").body();
        assertThat(ids(some)).containsExactly(skates);
        assertThat(some.path("total").asInt()).isEqualTo(2);
        assertThat(some.path("counts").path("ACTIVE").asInt()).as("counts ignore the filter").isEqualTo(1);
        assertThat(mila.browser.get("/api/me/listings?size=51").status()).isEqualTo(422);
    }

    private void refused(long id, String field, Object value) {
        Answer answer = mila.browser.patch(Owner.mine(id), Map.of(field, value));
        assertThat(answer.status()).as(field + " " + answer.http().body()).isEqualTo(422);
        assertThat(Owner.fields(answer)).containsExactly(field);
    }

    private JsonNode act(long id, String action, int status) {
        Answer answer = mila.browser.post(Owner.mine(id) + "/" + action, null);
        assertThat(answer.status()).as(action).isEqualTo(status);
        return answer.body();
    }

    /** What the page for changing a listing would send if the person changed nothing. */
    private Map<String, Object> asItIs(long id) {
        JsonNode now = mila.browser.get(Owner.mine(id)).body();
        return new HashMap<>(Map.of("basedOn", now.path("version").asInt(), "title", now.path("title").asString(),
                "description", now.path("description").asString(), "category", now.path("category").path(2).path("slug").asString(),
                "condition", now.path("condition").asString(), "valueMinor", now.path("valueMinor").asLong(),
                "courier", now.path("courier").asBoolean(),
                "photos", now.path("photos").valueStream().map(p -> p.path("id").asString()).toList()));
    }

    @SuppressWarnings("unchecked")
    private static List<String> photos(Map<String, Object> content) {
        return (List<String>) content.get("photos");
    }

    private static List<Long> ids(JsonNode page) {
        return page.path("items").valueStream().map(l -> l.path("id").asLong()).toList();
    }

    private static List<Answer> atOnce(List<Callable<Answer>> tasks) throws Exception {
        try (ExecutorService pool = Executors.newFixedThreadPool(tasks.size())) {
            List<Answer> answers = new ArrayList<>();
            for (Future<Answer> answer : pool.invokeAll(tasks)) {
                answers.add(answer.get());
            }
            return answers;
        }
    }
}
