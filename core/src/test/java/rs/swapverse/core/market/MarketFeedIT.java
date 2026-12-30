package rs.swapverse.core.market;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.RestClient;
import rs.swapverse.core.IntegrationTest;
import rs.swapverse.core.listing.Owner;
import rs.swapverse.messages.ListingChanged;
import rs.swapverse.messages.ListingState;
import rs.swapverse.messages.MarketListing;
import rs.swapverse.messages.MarketSnapshot;
import rs.swapverse.messages.Topology;

/** What the matching service hears about listings. */
class MarketFeedIT extends IntegrationTest {
    @LocalServerPort
    private int port;
    @Autowired
    private JdbcClient db;
    @Autowired
    private RabbitTemplate rabbit;
    @Autowired
    private AmqpAdmin admin;
    @Autowired
    private TopicExchange exchange;
    private String queue;
    private Owner mila;

    @BeforeEach
    void listen() {
        mila = new Owner(port, "Mila", place("Grbavica"));
        Queue heard = QueueBuilder.durable("test." + UUID.randomUUID()).expires(60_000).build();
        queue = admin.declareQueue(heard);
        admin.declareBinding(BindingBuilder.bind(heard).to(exchange).with(Topology.LISTING_CHANGED));
    }

    @Test
    void everyChangeOfAPublishedListingIsSent() {
        long wanted = new Owner(port, "Luka", place("Podbara")).published("Gitara", Map.of());
        assertThat(next(wanted).state()).isEqualTo(ListingState.ON_MARKET);
        long id = mila.published("Bicikl", Map.of("courier", true));

        ListingChanged published = next(id);
        assertThat(published.state()).isEqualTo(ListingState.ON_MARKET);
        MarketListing listing = published.listing();
        assertThat(listing.ownerId()).isEqualTo(mila.id);
        assertThat(listing.categoryId()).isEqualTo(category("gradski-bicikli"));
        assertThat(listing.condition()).isEqualTo("GOOD");
        assertThat(listing.valueMinor()).isEqualTo(2_200_000);
        assertThat(listing.courier()).isTrue();
        assertThat(listing.latitude()).isBetween(45.0, 45.5);
        assertThat(listing.wish().categories()).containsExactly(category("akusticne-gitare"));
        assertThat(listing.wish().maxPayMinor()).isEqualTo(500_000);
        assertThat(listing.wish().favourites()).isEmpty();

        assertThat(mila.browser.post("/api/me/wishes", Map.of("wantedId", wanted, "listingIds", List.of(id))).status()).isEqualTo(204);
        ListingChanged wish = next(id);
        assertThat(wish.revision()).isGreaterThan(published.revision());
        assertThat(wish.listing().wish().favourites()).isEqualTo(Set.of(wanted));

        mila.browser.post(Owner.mine(id) + "/pause", null);
        assertThat(next(id)).satisfies(paused -> {
            assertThat(paused.state()).isEqualTo(ListingState.PAUSED);
            assertThat(paused.listing()).isEqualTo(wish.listing());
        });

        mila.browser.patch("/api/me/profile", Map.of("placeId", place("Podbara")));
        assertThat(next(id).listing().latitude()).as("measured from the new place").isNotEqualTo(listing.latitude());

        mila.browser.post(Owner.mine(id) + "/withdraw", null);
        assertThat(next(id)).satisfies(gone -> {
            assertThat(gone.state()).isEqualTo(ListingState.GONE);
            assertThat(gone.listing()).isNull();
        });
    }

    @Test
    void draftsStayInCore() {
        long draft = mila.draft();
        mila.browser.patch(Owner.mine(draft), mila.content(draft, "Bicikl"));
        mila.want(draft, Map.of());
        long published = mila.published("Drugi bicikl", Map.of());

        ListingChanged first = rabbit.receiveAndConvert(queue, 10_000, ParameterizedTypeReference.forType(ListingChanged.class));
        assertThat(first.listingId()).isEqualTo(published);
        assertThat(ids(snapshot())).contains(published).doesNotContain(draft);
    }

    @Test
    void snapshotHasTheWholeMarket() {
        long active = mila.published("Bicikl", Map.of());
        long paused = mila.published("Pauziran bicikl", Map.of());
        long gone = mila.published("Povučen bicikl", Map.of());
        mila.browser.post(Owner.mine(paused) + "/pause", null);
        mila.browser.post(Owner.mine(gone) + "/withdraw", null);

        MarketSnapshot market = snapshot();

        assertThat(ids(market)).contains(active, paused).doesNotContain(gone);
        assertThat(market.listings()).filteredOn(l -> l.listingId() == paused).singleElement()
                .extracting(ListingChanged::state).isEqualTo(ListingState.PAUSED);
        assertThat(market.listings()).allMatch(l -> l.revision() == market.revision());
        assertThat(market.parents()).containsEntry(category("gradski-bicikli"), category("bicikli"));
        assertThat(snapshot().revision()).isGreaterThan(market.revision());
    }

    private ListingChanged next(long listing) {
        for (int i = 0; i < 20; i++) {
            ListingChanged change = rabbit.receiveAndConvert(queue, 10_000, ParameterizedTypeReference.forType(ListingChanged.class));
            assertThat(change).as("a change of listing %d", listing).isNotNull();
            if (change.listingId() == listing) {
                return change;
            }
        }
        throw new AssertionError("Only other listings changed");
    }

    private MarketSnapshot snapshot() {
        return RestClient.create("http://localhost:" + port).get().uri("/internal/market").retrieve().body(MarketSnapshot.class);
    }

    private static List<Long> ids(MarketSnapshot market) {
        return market.listings().stream().map(ListingChanged::listingId).toList();
    }

    private int place(String name) {
        return db.sql("SELECT id FROM place WHERE city = 'Novi Sad' AND name = ?").param(name).query(Integer.class).single();
    }

    private long category(String slug) {
        return db.sql("SELECT id FROM category WHERE slug = ?").param(slug).query(Long.class).single();
    }
}
