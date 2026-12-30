package rs.swapverse.core.listing.repo;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import rs.swapverse.core.listing.domain.Listing;
import rs.swapverse.core.listing.domain.ListingStatus;

/** Queries for an owner ask for the owner too, so somebody else's listing is never found. */
@Repository
public interface ListingRepository extends JpaRepository<Listing, Long>, JpaSpecificationExecutor<Listing> {
    Optional<Listing> findByIdAndOwnerId(Long id, Long ownerId);

    /** Other changes of this listing wait until the transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM Listing l WHERE l.id = :id AND l.owner.id = :ownerId")
    Optional<Listing> lock(long id, long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM Listing l WHERE l.id = :id")
    Optional<Listing> lock(long id);

    @Modifying
    @Query("UPDATE Listing l SET l.preferencesNo = null WHERE l.id = :id")
    void forgetPreferences(long id);

    Page<Listing> findAllByOwnerIdAndStatusIn(Long ownerId, Collection<ListingStatus> statuses, Pageable page);

    List<Listing> findAllByOwnerIdAndStatusIn(Long ownerId, Collection<ListingStatus> statuses, Sort sort);

    @Query("""
            SELECT l.id FROM Listing l WHERE l.owner.id = :ownerId
              AND l.status IN (ListingStatus.ACTIVE, ListingStatus.PAUSED, ListingStatus.RESERVED) ORDER BY l.id""")
    List<Long> findPublishedIds(long ownerId);

    @Query("""
            SELECT new rs.swapverse.core.listing.repo.StatusCount(l.status, count(l)) FROM Listing l
            WHERE l.owner.id = :ownerId GROUP BY l.status""")
    List<StatusCount> countByStatus(long ownerId);

    /** A reserved one can be opened too, because people in its circle look at it. */
    @Query("""
            SELECT l FROM Listing l JOIN FETCH l.version JOIN FETCH l.owner o
            WHERE l.id = :id AND l.status IN (ListingStatus.ACTIVE, ListingStatus.RESERVED) AND o.status = AccountStatus.ACTIVE""")
    Optional<Listing> findPublic(long id);

    /** Of active listings in a category of any level. */
    @Query("""
            SELECT new rs.swapverse.core.listing.repo.ValueRange(count(l), min(v.valueMinor),
                percentile_disc(0.25) WITHIN GROUP (ORDER BY v.valueMinor),
                percentile_disc(0.75) WITHIN GROUP (ORDER BY v.valueMinor), max(v.valueMinor))
            FROM Listing l JOIN l.version v JOIN l.owner o JOIN v.category c LEFT JOIN c.parent k LEFT JOIN k.parent g
            WHERE l.status = ListingStatus.ACTIVE AND o.status = AccountStatus.ACTIVE AND :category IN (c.slug, k.slug, g.slug)""")
    ValueRange valueRange(String category);
}
