package rs.swapverse.core.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.HttpCookie;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
import rs.swapverse.core.auth.domain.CountedAttempt;

class AuthIT extends IntegrationTest {
    private static final String PASSWORD = "dugačka lozinka 1";

    @LocalServerPort
    private int port;
    @Autowired
    private JdbcClient db;
    private Browser browser;
    private String email;

    @BeforeEach
    void newPerson() {
        browser = new Browser(port);
        email = UUID.randomUUID() + "@example.com";
    }

    @Test
    void signUpOpensASessionAndKeepsOnlyAHashOfThePassword() {
        Answer answer = signUp(browser, email);

        assertThat(answer.status()).isEqualTo(201);
        assertThat(answer.body().path("firstName").asString()).isEqualTo("Mila");
        assertThat(answer.body().path("role").asString()).isEqualTo("USER");
        Answer me = browser.get("/api/me");
        assertThat(me.status()).isEqualTo(200);
        assertThat(me.body().path("email").asString()).isEqualTo(email);
        assertThat(me.body().path("place").isNull()).isTrue();
        assertThat(me.http().body()).doesNotContain("assword");
        String hash = db.sql("SELECT password_hash FROM app_user WHERE email = ?").param(email).query(String.class).single();
        assertThat(hash).startsWith("{bcrypt}").doesNotContain(PASSWORD);
    }

    @Test
    void sessionCookieIsHiddenFromScriptsAndChangesWithEverySignIn() {
        signUp(browser, email);
        HttpCookie first = browser.cookie("SESSION").orElseThrow();
        String firstToken = browser.cookie("XSRF-TOKEN").orElseThrow().getValue();
        assertThat(first.isHttpOnly()).isTrue();
        assertThat(first.getMaxAge()).as("disappears with the browser").isEqualTo(-1);

        Answer again = signIn(browser, email, PASSWORD, true);

        assertThat(again.http().headers().allValues("Set-Cookie")).anyMatch(c -> c.startsWith("SESSION=") && c.contains("SameSite=Lax"));
        HttpCookie second = browser.cookie("SESSION").orElseThrow();
        assertThat(second.getValue()).isNotEqualTo(first.getValue());
        assertThat(second.getMaxAge()).as("remembered").isPositive();
        assertThat(browser.cookie("XSRF-TOKEN").orElseThrow().getValue()).isNotEqualTo(firstToken);
        Browser thief = new Browser(port);
        thief.setCookie(first);
        assertThat(thief.get("/api/me").status()).as("the old session").isEqualTo(401);
    }

    @Test
    void signOutEndsTheSessionOnTheServer() {
        signUp(browser, email);
        HttpCookie session = browser.cookie("SESSION").orElseThrow();

        assertThat(browser.post("/api/auth/sign-out", null).status()).isEqualTo(204);

        browser.setCookie(session);
        assertThat(browser.get("/api/me").code()).isEqualTo("NOT_SIGNED_IN");
        assertThat(browser.post("/api/auth/sign-out", null).status()).as("without a session").isEqualTo(204);
    }

    @Test
    void addressHasOneAccountWhateverTheCase() throws Exception {
        List<Answer> answers = atOnce(8, () -> signUp(new Browser(port), email));
        assertThat(answers).extracting(Answer::status).containsOnly(201, 409).containsOnlyOnce(201);

        Answer upperCase = signUp(browser, email.toUpperCase());
        assertThat(upperCase.code()).isEqualTo("EMAIL_TAKEN");
        assertThat(signIn(browser, " " + email.toUpperCase(), PASSWORD, false).status()).isEqualTo(200);
    }

    @Test
    void wrongPasswordAndUnknownAddressLookTheSameAndBothRunOutOfAttempts() {
        signUp(new Browser(port), email);
        String unknown = UUID.randomUUID() + "@example.com";

        for (int left = 4; left > 0; left--) {
            Answer known = signIn(browser, email, "pogrešna lozinka", false);
            Answer nobody = signIn(browser, unknown, "pogrešna lozinka", false);
            assertThat(known.status()).isEqualTo(401);
            assertThat(known.code()).isEqualTo("BAD_CREDENTIALS");
            assertThat(known.body().path("attemptsLeft").asInt()).isEqualTo(left);
            assertThat(nobody.http().body()).isEqualTo(known.http().body());
        }
        for (String address : List.of(email, unknown)) {
            Answer last = signIn(browser, address, "pogrešna lozinka", false);
            assertThat(last.status()).isEqualTo(429);
            assertThat(last.code()).isEqualTo("TOO_MANY_ATTEMPTS");
            assertThat(last.http().headers().firstValueAsLong("Retry-After").orElseThrow()).isBetween(800L, 900L);
        }
        assertThat(signIn(browser, email, PASSWORD, false).status()).as("right password too late").isEqualTo(429);

        db.sql("UPDATE sign_in_attempt SET expires_at = now() WHERE email = ?").param(email).update();
        assertThat(signIn(browser, email, "pogrešna lozinka", false).body().path("attemptsLeft").asInt()).isEqualTo(4);
        assertThat(signIn(browser, email, PASSWORD, false).status()).isEqualTo(200);
        assertThat(signIn(browser, email, "pogrešna lozinka", false).body().path("attemptsLeft").asInt())
                .as("counted from the start after a sign-in").isEqualTo(4);
    }

    @Test
    void attemptsSentAtOnceDoNotGetAroundTheLimit() throws Exception {
        List<Answer> answers = atOnce(30, () -> signIn(new Browser(port), email, "pogrešna lozinka", false));

        assertThat(answers).extracting(Answer::status).containsOnly(401, 429);
        assertThat(answers).filteredOn(a -> a.status() == 401).hasSize(CountedAttempt.LIMIT - 1);
    }

    @Test
    void everyoneChangesOnlyTheirOwnProfile() {
        Browser other = new Browser(port);
        signUp(browser, email);
        long otherId = signUp(other, UUID.randomUUID() + "@example.com").body().path("id").asLong();
        int place = browser.get("/api/places?q=grbavica").body().path("items").path(0).path("id").asInt();

        Answer changed = browser.patch("/api/me/profile", Map.of("id", otherId, "firstName", " Jelena ", "about", "Vozim\nbicikl",
                "placeId", place, "maxDistanceKm", 4));

        assertThat(changed.status()).isEqualTo(200);
        assertThat(changed.body().path("firstName").asString()).isEqualTo("Jelena");
        assertThat(changed.body().path("lastName").asString()).as("not sent").isEqualTo("Savić");
        assertThat(changed.body().path("place").path("city").asString()).isEqualTo("Novi Sad");
        assertThat(browser.get("/api/me").body()).isEqualTo(changed.body());
        assertThat(other.get("/api/me").body().path("firstName").asString()).isEqualTo("Mila");
        assertThat(browser.patch("/api/me/profile", Map.of("about", "")).body().path("about").asString()).isEmpty();
        assertThat(browser.patch("/api/me/profile", Map.of()).body().path("maxDistanceKm").asInt()).isEqualTo(4);
    }

    @Test
    void withoutASessionOrTheCsrfTokenNothingCanBeChanged() {
        assertThat(browser.get("/api/me").code()).isEqualTo("NOT_SIGNED_IN");
        assertThat(browser.patch("/api/me/profile", Map.of("firstName", "X")).status()).isEqualTo(401);
        assertThat(browser.get("/api/does-not-exist").status()).isEqualTo(401);

        signUp(browser, email);
        Answer forged = browser.send("PATCH", "/api/me/profile", Map.of("firstName", "X"), false);
        assertThat(forged.status()).isEqualTo(403);
        assertThat(forged.code()).isEqualTo("CSRF");
        assertThat(browser.send("POST", "/api/auth/sign-in", Map.of(), false).code()).isEqualTo("CSRF");
        assertThat(browser.get("/api/admin/users").code()).isEqualTo("FORBIDDEN");
        assertThat(browser.get("/api/me").body().path("firstName").asString()).isEqualTo("Mila");
    }

    @Test
    void suspendedAccountLosesAccessAtOnceAndAClosedOneDoesNotExist() {
        signUp(browser, email);
        setStatus("SUSPENDED");
        assertThat(browser.get("/api/me").status()).isEqualTo(401);
        assertThat(signIn(browser, email, PASSWORD, false).code()).isEqualTo("ACCOUNT_SUSPENDED");
        assertThat(signIn(browser, email, "pogrešna lozinka", false).code()).isEqualTo("BAD_CREDENTIALS");

        setStatus("DEACTIVATED");
        assertThat(signIn(browser, email, PASSWORD, false).code()).isEqualTo("BAD_CREDENTIALS");
    }

    @Test
    void wrongInputSaysWhichFieldsAreWrong() {
        Answer empty = browser.post("/api/auth/sign-up", Map.of("firstName", "  ", "email", "mila@example", "password", "kratka"));
        assertThat(empty.status()).isEqualTo(422);
        assertThat(empty.code()).isEqualTo("INVALID");
        assertThat(empty.http().headers().firstValue("Content-Type")).hasValue("application/problem+json");
        assertThat(empty.body().path("errors").findValuesAsString("field"))
                .containsExactlyInAnyOrder("firstName", "lastName", "email", "password", "acceptsTerms");

        assertThat(fields(person(email, "š".repeat(37)))).as("74 bytes").containsExactly("password");
        assertThat(fields(person("a\u0000b@example.com", PASSWORD))).containsExactly("email");
        assertThat(browser.post("/api/auth/sign-up", "{\"firstName\":").code()).isEqualTo("BAD_REQUEST");

        assertThat(browser.post("/api/auth/sign-up", person(email, "š".repeat(36))).status()).as("72 bytes").isEqualTo(201);
        assertThat(signIn(browser, email, "š".repeat(36) + "x", false).status()).as("only the start is right").isEqualTo(401);
        assertThat(browser.patch("/api/me/profile", Map.of("placeId", -1, "firstName", "A")).body().path("errors")
                .findValuesAsString("field")).containsExactly("placeId");
        assertThat(browser.patch("/api/me/profile", Map.of("maxDistanceKm", 21, "firstName", " ", "about", "a\u0000"))
                .body().path("errors").findValuesAsString("field")).containsExactlyInAnyOrder("maxDistanceKm", "firstName", "about");
    }

    @Test
    void placesAreFoundWithoutAccents() {
        assertThat(names("?q=grbav%20novi")).containsExactly("Grbavica");
        assertThat(names("?q=SABAC&size=1")).containsExactly("Šabac");
        assertThat(names("?q=novi%20sad&size=1")).containsExactly("Novi Sad");
        assertThat(names("?q=%25")).isEmpty();
        assertThat(names("?q=_")).isEmpty();
        assertThat(names("?size=3")).containsExactly("Ada", "Aleksandrovac", "Aleksinac");
        assertThat(browser.get("/api/places?q=novi%20sad").body().path("total").asInt()).isGreaterThan(70);
        assertThat(browser.get("/api/places?size=51").body().path("errors").findValuesAsString("field")).containsExactly("size");
        assertThat(browser.get("/api/places?page=x").status()).isEqualTo(400);
    }

    private List<String> names(String query) {
        return browser.get("/api/places" + query).body().path("items").findValuesAsString("name");
    }

    private List<String> fields(Map<String, Object> person) {
        return browser.post("/api/auth/sign-up", person).body().path("errors").findValuesAsString("field");
    }

    private void setStatus(String status) {
        db.sql("UPDATE app_user SET status = ? WHERE email = ?").params(status, email).update();
    }

    private static Map<String, Object> person(String email, String password) {
        return new HashMap<>(Map.of("firstName", "Mila", "lastName", "Savić", "email", email, "password", password, "acceptsTerms", true));
    }

    private static Answer signUp(Browser browser, String email) {
        return browser.post("/api/auth/sign-up", person(email, PASSWORD));
    }

    private static Answer signIn(Browser browser, String email, String password, boolean remember) {
        return browser.post("/api/auth/sign-in", Map.of("email", email, "password", password, "remember", remember));
    }

    private static List<Answer> atOnce(int times, Callable<Answer> request) throws Exception {
        try (ExecutorService threads = Executors.newFixedThreadPool(times)) {
            List<Answer> answers = new ArrayList<>();
            for (Future<Answer> f : threads.invokeAll(Collections.nCopies(times, request))) {
                answers.add(f.get());
            }
            return answers;
        }
    }
}
