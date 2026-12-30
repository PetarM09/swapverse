package rs.swapverse.core.preference.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record PreferenceSetId(@Column(name = "listing_id") Long listingId, @Column(name = "version_no") Integer versionNo) {}
