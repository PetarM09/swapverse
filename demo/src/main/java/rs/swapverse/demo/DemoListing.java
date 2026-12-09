package rs.swapverse.demo;

import rs.swapverse.graph.weight.Offer;
import rs.swapverse.graph.weight.Wish;

/** A listing of the demo market: the offer, the wish of its owner and the owner's name. */
record DemoListing(Offer offer, Wish wish, String owner) {}
