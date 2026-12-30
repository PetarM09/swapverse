package rs.swapverse.matching.engine;

import java.util.ArrayList;
import java.util.List;
import rs.swapverse.graph.weight.CompatibilityRules;
import rs.swapverse.graph.weight.Offer;
import rs.swapverse.graph.weight.Wish;
import rs.swapverse.messages.Match;
import rs.swapverse.messages.MatchLevel;
import rs.swapverse.messages.MatchReason;

/** Puts the level the engine gave to an offer into words. */
final class MatchRating {
    private MatchRating() {}

    static MatchLevel level(int level) {
        return MatchLevel.values()[level - 1];
    }

    static Match match(Offer offer, int level, Offer receiver, Wish wish) {
        return new Match(offer.listingId(), level(level), reasons(offer, receiver, wish),
                offer.valueMinor() - receiver.valueMinor());
    }

    private static List<MatchReason> reasons(Offer offer, Offer receiver, Wish wish) {
        if (wish.favourites().contains(offer.listingId())) {
            return List.of(MatchReason.FAVOURITE);
        }
        if (!wish.categories().contains(offer.categoryId())) {
            return List.of(MatchReason.RELATED);
        }
        List<MatchReason> reasons = new ArrayList<>();
        if (offer.condition().stepsBelow(wish.minCondition()) > 0) {
            reasons.add(MatchReason.CONDITION_LOWER);
        }
        if (!CompatibilityRules.equalValue(offer.valueMinor(), receiver.valueMinor())) {
            reasons.add(MatchReason.VALUE_FAR);
        }
        return reasons.isEmpty() ? List.of(MatchReason.FITS) : List.copyOf(reasons);
    }
}
