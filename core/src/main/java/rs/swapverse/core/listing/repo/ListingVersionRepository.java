package rs.swapverse.core.listing.repo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import rs.swapverse.core.listing.domain.ListingVersion;
import rs.swapverse.core.listing.domain.ListingVersionId;

@Repository
public interface ListingVersionRepository extends JpaRepository<ListingVersion, ListingVersionId> {
    @Query("SELECT v FROM ListingVersion v WHERE v.id.listingId = :listingId ORDER BY v.id.versionNo DESC")
    List<ListingVersion> findAllOfListing(long listingId);
}
