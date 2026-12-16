package rs.swapverse.graph.live;

import rs.swapverse.graph.weight.Offer;
import rs.swapverse.graph.weight.Wish;

public record ListingAdded(Offer offer, Wish wish) implements MarketEvent {}
