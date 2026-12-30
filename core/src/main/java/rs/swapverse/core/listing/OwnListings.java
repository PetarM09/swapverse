package rs.swapverse.core.listing;

import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import rs.swapverse.core.common.exception.ApiException;
import rs.swapverse.core.common.exception.ConflictException;
import rs.swapverse.core.common.exception.NotFoundException;
import rs.swapverse.core.listing.domain.Listing;
import rs.swapverse.core.listing.domain.ListingStatus;
import rs.swapverse.core.listing.repo.ListingRepository;

/** Finds listings of one owner. Somebody else's gets the same answer as one that does not exist. */
@Component
@RequiredArgsConstructor
public class OwnListings {
    private final ListingRepository listings;

    public Listing find(long owner, long id) {
        return listings.findByIdAndOwnerId(id, owner).orElseThrow(OwnListings::notFound);
    }

    /** Other changes of this listing wait until the transaction ends. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Listing lock(long owner, long id, Set<ListingStatus> allowed) {
        Listing listing = listings.lock(id, owner).orElseThrow(OwnListings::notFound);
        if (!allowed.contains(listing.getStatus())) {
            throw changed(listing.getStatus());
        }
        return listing;
    }

    /** Before the preferences of a draft are deleted. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void forgetPreferences(long draft) {
        listings.forgetPreferences(draft);
    }

    public static ApiException changed(ListingStatus status) {
        return new ConflictException("LISTING_CHANGED", "Oglas se u međuvremenu promenio, osveži stranu")
                .with("listingStatus", status);
    }

    private static ApiException notFound() {
        return new NotFoundException("Taj oglas ne postoji");
    }
}
