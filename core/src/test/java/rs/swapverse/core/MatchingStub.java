package rs.swapverse.core;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.function.Function;
import rs.swapverse.messages.MarketListing;
import rs.swapverse.messages.MatchQuery;
import rs.swapverse.messages.MatchResult;
import rs.swapverse.messages.Neighbours;
import tools.jackson.databind.json.JsonMapper;

/** Stands in for the matching service. Until a test says what to answer, it is as if it were down. */
public final class MatchingStub {
    private static final JsonMapper JSON = new JsonMapper();

    private final HttpServer server;
    private volatile Function<MatchQuery, MatchResult> matches;
    private volatile Function<MarketListing, Neighbours> neighbours;

    MatchingStub() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.createContext("/internal/matches", exchange -> {
            Function<MatchQuery, MatchResult> answer = matches;
            answer(exchange, answer == null ? null : answer.apply(JSON.readValue(exchange.getRequestBody(), MatchQuery.class)));
        });
        server.createContext("/internal/neighbours", exchange -> {
            Function<MarketListing, Neighbours> answer = neighbours;
            answer(exchange, answer == null ? null : answer.apply(JSON.readValue(exchange.getRequestBody(), MarketListing.class)));
        });
        server.start();
    }

    public void matches(Function<MatchQuery, MatchResult> answer) {
        matches = answer;
    }

    public void neighbours(Function<MarketListing, Neighbours> answer) {
        neighbours = answer;
    }

    String url() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    private static void answer(HttpExchange exchange, Object body) throws IOException {
        byte[] bytes = body == null ? new byte[0] : JSON.writeValueAsBytes(body);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(body == null ? 503 : 200, bytes.length == 0 ? -1 : bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
