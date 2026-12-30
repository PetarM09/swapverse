package rs.swapverse.core.preference.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import rs.swapverse.core.preference.domain.PreferenceSet;
import rs.swapverse.core.preference.domain.PreferenceSetId;

@Repository
public interface PreferenceSetRepository extends JpaRepository<PreferenceSet, PreferenceSetId> {
    /** With their categories and wishes. */
    @Modifying
    @Query("DELETE FROM PreferenceSet p WHERE p.id.listingId = :listingId")
    void deleteAllOfListing(long listingId);
}
