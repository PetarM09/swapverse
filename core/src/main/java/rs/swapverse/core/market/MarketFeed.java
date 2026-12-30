package rs.swapverse.core.market;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import rs.swapverse.core.listing.repo.ListingRepository;
import rs.swapverse.core.market.domain.OutboxEvent;
import rs.swapverse.core.market.repo.OutboxEventRepository;

/** Remembers which listings the matching service has to hear about. {@link MarketPublisher} sends them. */
@Component
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class MarketFeed {
    private final OutboxEventRepository outbox;
    private final ListingRepository listings;

    public void changed(long listingId) {
        outbox.save(OutboxEvent.listingChanged(listingId));
    }

    /** Distances are measured from the owner's place. */
    public void ownerMoved(long owner) {
        listings.findPublishedIds(owner).forEach(this::changed);
    }
}
