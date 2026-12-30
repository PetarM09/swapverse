package rs.swapverse.core.listing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import rs.swapverse.core.Browser;
import rs.swapverse.core.Browser.Answer;
import rs.swapverse.core.photo.storage.Pictures;
import tools.jackson.databind.JsonNode;

/** A signed-in person with a part of town, and shortcuts for making listings. */
public final class Owner {
    public final Browser browser;
    public final long id;

    public Owner(int port, String firstName, Integer placeId) {
        browser = new Browser(port);
        Answer account = browser.post("/api/auth/sign-up", Map.of("firstName", firstName, "lastName", "Popov",
                "email", UUID.randomUUID() + "@example.com", "password", "dugačka lozinka 1", "acceptsTerms", true));
        assertThat(account.status()).isEqualTo(201);
        id = account.body().path("id").asLong();
        if (placeId != null) {
            assertThat(browser.patch("/api/me/profile", Map.of("placeId", placeId)).status()).isEqualTo(200);
        }
    }

    public long draft() {
        Answer answer = browser.post("/api/me/listings", Map.of());
        assertThat(answer.status()).isEqualTo(201);
        return answer.body().path("id").asLong();
    }

    public String photo(long listing) {
        Answer answer = browser.upload(mine(listing) + "/images", "photo", "slika.jpg", Pictures.jpg(400, 300));
        assertThat(answer.status()).as(answer.http().body()).isEqualTo(201);
        return answer.body().path("id").asString();
    }

    /** Everything a listing needs, ready to be changed. */
    public Map<String, Object> content(long listing, String title) {
        return new HashMap<>(Map.of("title", title, "description", "Radi kako treba", "category", "gradski-bicikli",
                "condition", "GOOD", "valueMinor", 2_200_000, "courier", false, "photos", List.of(photo(listing))));
    }

    public long published(String title, Map<String, Object> other) {
        long listing = draft();
        Map<String, Object> content = content(listing, title);
        content.putAll(other);
        assertThat(browser.patch(mine(listing), content).status()).isEqualTo(200);
        want(listing, Map.of());
        Answer answer = browser.post(mine(listing) + "/publish", null);
        assertThat(answer.status()).as(answer.http().body()).isEqualTo(200);
        return listing;
    }

    /** Akustične gitare, at least good, up to 5,000 din either way and 20 km, unless told otherwise. */
    public Answer want(long listing, Map<String, Object> other) {
        Map<String, Object> wanted = new HashMap<>(Map.of("categories", List.of("akusticne-gitare"), "acceptRelated", false,
                "minCondition", "GOOD", "maxPayMinor", 500_000, "maxReceiveMinor", 500_000, "maxDistanceKm", 20));
        wanted.putAll(other);
        return browser.put(mine(listing) + "/preferences", wanted);
    }

    public static String mine(long listing) {
        return "/api/me/listings/" + listing;
    }

    public static List<String> fields(Answer answer) {
        return answer.body().path("errors").valueStream().map((JsonNode e) -> e.path("field").asString()).toList();
    }
}
