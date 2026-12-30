package rs.swapverse.core.listing.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record ListingVersionId(@Column(name = "listing_id") Long listingId, @Column(name = "version_no") Integer versionNo) {}
