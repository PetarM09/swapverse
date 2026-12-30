package rs.swapverse.core;

import java.io.IOException;
import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Sends requests like the web app: keeps cookies and sends the CSRF token back in a header. */
public final class Browser {
    private static final JsonMapper JSON = new JsonMapper();

    public record Answer(int status, JsonNode body, HttpResponse<String> http) {
        public String code() {
            return body.path("code").asString();
        }
    }

    private final String server;
    private final CookieManager cookies = new CookieManager();
    private final HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build();

    public Browser(int port) {
        server = "http://localhost:" + port;
        get("/api/places?size=1"); // the first answer brings the CSRF token
    }

    public Answer get(String path) {
        return send("GET", path, null, true);
    }

    public Answer post(String path, Object body) {
        return send("POST", path, body, true);
    }

    public Answer patch(String path, Object body) {
        return send("PATCH", path, body, true);
    }

    public Answer send(String method, String path, Object body, boolean withCsrfToken) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(server + path))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body instanceof String text ? text : JSON.writeValueAsString(body)));
        if (withCsrfToken) {
            cookie("XSRF-TOKEN").ifPresent(token -> request.header("X-XSRF-TOKEN", token.getValue()));
        }
        try {
            HttpResponse<String> answer = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
            return new Answer(answer.statusCode(), JSON.readTree(answer.body().isEmpty() ? "{}" : answer.body()), answer);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    public Optional<HttpCookie> cookie(String name) {
        return cookies.getCookieStore().getCookies().stream().filter(c -> c.getName().equals(name)).findFirst();
    }

    public void setCookie(HttpCookie cookie) {
        cookies.getCookieStore().add(URI.create(server), cookie);
    }
}
