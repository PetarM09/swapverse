package rs.swapverse.core.photo.repo;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import rs.swapverse.core.photo.domain.Photo;

/** Unused photos are on no draft and on no version. */
@Repository
public interface PhotoRepository extends JpaRepository<Photo, UUID> {
    String UNUSED = """
             NOT EXISTS (SELECT 1 FROM ListingVersion v JOIN v.photoIds used WHERE used = p.id)
             AND NOT EXISTS (SELECT 1 FROM ListingDraft d WHERE d.listingId = p.listingId AND array_contains(d.photoIds, p.id))
            """;

    List<Photo> findAllByListingId(Long listingId);

    @Query("SELECT count(p) FROM Photo p WHERE p.listingId = :listingId AND" + UNUSED)
    long countUnused(long listingId);

    @Query("SELECT p FROM Photo p WHERE p.listingId = :listingId AND p.createdAt < :before AND" + UNUSED)
    List<Photo> findUnused(long listingId, Instant before);

    @Query("SELECT DISTINCT p.listingId FROM Photo p WHERE p.createdAt < :before AND" + UNUSED)
    List<Long> findListingsWithUnused(Instant before);
}
