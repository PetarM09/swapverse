package rs.swapverse.core.market;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import rs.swapverse.core.Browser;
import rs.swapverse.core.Browser.Answer;
import rs.swapverse.core.IntegrationTest;
import rs.swapverse.core.listing.Owner;
import rs.swapverse.messages.Match;
import rs.swapverse.messages.MatchLevel;
import rs.swapverse.messages.MatchQuery;
import rs.swapverse.messages.MatchReason;
import rs.swapverse.messages.MatchResult;
import rs.swapverse.messages.Neighbours;
import tools.jackson.databind.JsonNode;

/** What a person sees of the answers of the matching service. */
class MatchesIT extends IntegrationTest {
    @LocalServerPort
    private int port;
    @Autowired
    private JdbcClient db;
    private final AtomicReference<MatchQuery> asked = new AtomicReference<>();
    private Owner mila;
    private Owner luka;

    @BeforeEach
    void people() {
        int place = db.sql("SELECT id FROM place WHERE city = 'Novi Sad' AND name = 'Grbavica'").query(Integer.class).single();
        mila = new Owner(port, "Mila", place);
        luka = new Owner(port, "Luka", place);
    }

    @AfterEach
    void matchingIsDown() {
        MATCHING.matches(null);
        MATCHING.neighbours(null);
    }

    @Test
    void savedPreferencesAreCompared() {
        long mine = mila.published("Bicikl", Map.of());
        long guitar = luka.published("Gitara", Map.of("valueMinor", 2_500_000));
        long gone = luka.published("Povučena gitara", Map.of());
        luka.browser.post(Owner.mine(gone) + "/withdraw", null);
        answerWith(new Match(gone, MatchLevel.EXCELLENT, List.of(MatchReason.FITS), 0),
                new Match(guitar, MatchLevel.GOOD, List.of(MatchReason.CONDITION_LOWER), 300_000));

        JsonNode found = mila.browser.get(Owner.mine(mine) + "/matches").body();

        assertThat(found.path("total").asInt()).isEqualTo(3);
        assertThat(found.path("excellent").asInt()).isEqualTo(1);
        assertThat(found.path("weak").asInt()).isZero();
        assertThat(found.path("byCourier").asInt()).isEqualTo(1);
        assertThat(found.path("best").size()).as("one has just been withdrawn").isEqualTo(1);
        JsonNode best = found.path("best").path(0);
        assertThat(best.path("listing").path("title").asString()).isEqualTo("Gitara");
        assertThat(best.path("reasons").path(0).asString()).isEqualTo("CONDITION_LOWER");
        assertThat(best.path("netCashMinor").asLong()).isEqualTo(300_000);
        assertThat(asked.get().size()).isEqualTo(5);
        assertThat(asked.get().listing().wish().maxPayMinor()).isEqualTo(500_000);
        assertThat(luka.browser.get(Owner.mine(mine) + "/matches").status()).as("somebody else's").isEqualTo(404);
    }

    @Test
    void previewUsesWhatIsBeingChosenAndSavesNothing() {
        long draft = mila.draft();
        Map<String, Object> wants = new HashMap<>(Map.of("categories", List.of("bmx"), "acceptRelated", true, "minCondition", "NEW"));
        String preview = Owner.mine(draft) + "/preferences/preview?size=0";
        Answer empty = mila.browser.post(preview, wants);
        assertThat(Owner.fields(empty)).as("nothing to compare yet").containsExactly("category", "condition", "valueMinor");

        mila.browser.patch(Owner.mine(draft), mila.content(draft, "Bicikl"));
        answerWith();
        assertThat(mila.browser.post(preview, wants).status()).isEqualTo(200);
        assertThat(asked.get().listing().valueMinor()).isEqualTo(2_200_000);
        assertThat(asked.get().listing().wish().maxPayMinor()).as("not chosen yet, so no limit").isNull();
        assertThat(asked.get().listing().wish().maxDistanceKm()).isNull();
        assertThat(asked.get().listing().wish().minCondition()).isEqualTo("NEW");

        wants.putAll(Map.of("valueMinor", 900_000, "courier", true, "maxDistanceKm", 4));
        mila.browser.post(preview, wants);
        assertThat(asked.get().listing().valueMinor()).isEqualTo(900_000);
        assertThat(asked.get().listing().courier()).isTrue();
        assertThat(asked.get().listing().wish().maxDistanceKm()).isEqualTo(4);
        assertThat(mila.browser.get(Owner.mine(draft) + "/preferences").body().path("version").isNull()).isTrue();

        wants.put("categories", List.of("bicikli"));
        assertThat(Owner.fields(mila.browser.post(preview, wants))).as("not a precise one").containsExactly("categories");
    }

    @Test
    void searchCanStartFromMyListing() {
        String word = "usporedni" + System.nanoTime();
        long mine = mila.published(word + " moj", Map.of());
        long first = luka.published(word + " prvi", Map.of());
        long second = luka.published(word + " drugi", Map.of());
        long third = luka.published(word + " treći", Map.of());
        MATCHING.neighbours(listing -> listing.listingId() == mine
                ? new Neighbours(List.of(second, first), Set.of(first, third)) : new Neighbours(List.of(), Set.of()));
        String search = "/api/listings?q=" + word + "&offer=" + mine;

        assertThat(ids(mila.browser.get(search + "&sort=BEST"))).as("without mine, and what does not fit is last").containsExactly(second, first, third);
        assertThat(ids(mila.browser.get(search + "&accepting=true"))).containsExactly(third, first);
        JsonNode items = mila.browser.get(search).body().path("items");
        assertThat(items.valueStream().map(item -> item.path("acceptsOffer").asBoolean()).toList()).containsExactly(true, false, true);
        assertThat(mila.browser.get("/api/listings?q=" + word).body().path("items").path(0).path("acceptsOffer").isNull()).isTrue();

        assertThat(luka.browser.get(search).status()).as("somebody else's listing").isEqualTo(404);
        assertThat(Owner.fields(new Browser(port).get(search))).containsExactly("offer");
        assertThat(Owner.fields(mila.browser.get("/api/listings?sort=BEST"))).containsExactly("offer");
        assertThat(Owner.fields(mila.browser.get("/api/listings?offer=" + mila.draft()))).containsExactly("offer");
    }

    @Test
    void withoutTheMatchingServiceOnlyComparingStops() {
        long mine = mila.published("Bicikl", Map.of());

        Answer answer = mila.browser.get(Owner.mine(mine) + "/matches");

        assertThat(answer.status()).isEqualTo(503);
        assertThat(answer.code()).isEqualTo("MATCHING_UNAVAILABLE");
        assertThat(mila.browser.get("/api/listings").status()).isEqualTo(200);
    }

    private void answerWith(Match... best) {
        MATCHING.matches(query -> {
            asked.set(query);
            return new MatchResult(3, Map.of(MatchLevel.EXCELLENT, 1, MatchLevel.GOOD, 2, MatchLevel.WEAK, 0), 1, List.of(best));
        });
    }

    private static List<Long> ids(Answer answer) {
        assertThat(answer.status()).as(answer.http().body()).isEqualTo(200);
        return answer.body().path("items").valueStream().map(item -> item.path("id").asLong()).toList();
    }
}
