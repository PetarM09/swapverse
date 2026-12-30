package rs.swapverse.matching.engine;

import java.util.Set;
import java.util.stream.Collectors;
import rs.swapverse.graph.weight.Condition;
import rs.swapverse.graph.weight.Offer;
import rs.swapverse.graph.weight.Wish;
import rs.swapverse.messages.MarketListing;
import rs.swapverse.messages.MarketWish;

/** From the messages to the records of the engine. The engine uses int ids to keep a large market small. */
final class ListingMapper {
    private ListingMapper() {}

    static Offer offer(MarketListing listing) {
        return new Offer(Math.toIntExact(listing.listingId()), Math.toIntExact(listing.ownerId()),
                Math.toIntExact(listing.categoryId()), Condition.valueOf(listing.condition()), listing.valueMinor(),
                listing.latitude(), listing.longitude(), listing.courier());
    }

    static Wish wish(MarketWish wish) {
        return new Wish(ids(wish.categories()), Condition.valueOf(wish.minCondition()),
                wish.maxPayMinor() == null ? Wish.NO_LIMIT : wish.maxPayMinor(),
                wish.maxReceiveMinor() == null ? Wish.NO_LIMIT : wish.maxReceiveMinor(),
                wish.maxDistanceKm() == null ? Double.POSITIVE_INFINITY : wish.maxDistanceKm(),
                ids(wish.favourites()), wish.acceptRelated(), Set.of());
    }

    private static Set<Integer> ids(Set<Long> ids) {
        return ids.stream().map(Math::toIntExact).collect(Collectors.toSet());
    }
}
