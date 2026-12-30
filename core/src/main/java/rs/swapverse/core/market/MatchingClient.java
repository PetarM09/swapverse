package rs.swapverse.core.market;

import java.net.http.HttpClient;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import rs.swapverse.core.common.exception.ApiException;
import rs.swapverse.messages.MarketListing;
import rs.swapverse.messages.MatchQuery;
import rs.swapverse.messages.MatchResult;
import rs.swapverse.messages.Neighbours;

/** Asks the matching service. Without it everything works except comparing listings. */
@Component
class MatchingClient {
    private static final Logger LOG = LoggerFactory.getLogger(MatchingClient.class);

    private final RestClient matching;

    MatchingClient(@Value("${matching.url}") String url) {
        JdkClientHttpRequestFactory http = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(1)).build());
        http.setReadTimeout(Duration.ofSeconds(5));
        this.matching = RestClient.builder().baseUrl(url).requestFactory(http).build();
    }

    MatchResult matches(MatchQuery query) {
        return ask("/internal/matches", query, MatchResult.class);
    }

    Neighbours neighbours(MarketListing listing) {
        return ask("/internal/neighbours", listing, Neighbours.class);
    }

    private <T> T ask(String path, Object question, Class<T> answer) {
        try {
            return matching.post().uri(path).body(question).retrieve().body(answer);
        } catch (RestClientException e) {
            LOG.warn("The matching service does not answer: {}", e.getMessage());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "MATCHING_UNAVAILABLE",
                    "Trenutno ne možemo da uporedimo oglase, probaj malo kasnije");
        }
    }
}
