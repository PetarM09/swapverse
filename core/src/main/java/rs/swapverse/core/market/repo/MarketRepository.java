package rs.swapverse.core.market.repo;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import rs.swapverse.core.listing.domain.Listing;

/**
 * Listings the way the matching service needs them, read without entities because there can be very
 * many. A person without a place has none on the market.
 */
public interface MarketRepository extends Repository<Listing, Long> {
    @Query(value = "SELECT nextval('market_revision')", nativeQuery = true)
    long nextRevision();

    @Query("""
            SELECT l.id FROM Listing l
            WHERE l.status IN (ListingStatus.ACTIVE, ListingStatus.PAUSED, ListingStatus.RESERVED)
              AND l.owner.status = AccountStatus.ACTIVE
            ORDER BY l.id""")
    List<Long> findAllIds();

    @Query("""
            SELECT new rs.swapverse.core.market.repo.MarketRow(l.id, o.id, l.status, v.category.id, v.condition, v.valueMinor,
                v.courier, place.latitude, place.longitude, p.acceptRelated, p.minCondition, p.maxPayMinor, p.maxReceiveMinor,
                p.maxDistanceKm)
            FROM Listing l JOIN l.version v JOIN l.preferences p JOIN l.owner o JOIN l.ownerProfile f JOIN f.place place
            WHERE l.id IN :ids AND l.status IN (ListingStatus.ACTIVE, ListingStatus.PAUSED, ListingStatus.RESERVED)
              AND o.status = AccountStatus.ACTIVE
            ORDER BY l.id""")
    List<MarketRow> findRows(Collection<Long> ids);

    @Query("""
            SELECT new rs.swapverse.core.market.repo.ListingLink(l.id, c.id)
            FROM Listing l JOIN l.preferences p JOIN p.categories c WHERE l.id IN :ids""")
    List<ListingLink> findWantedCategories(Collection<Long> ids);

    @Query("""
            SELECT new rs.swapverse.core.market.repo.ListingLink(l.id, f)
            FROM Listing l JOIN l.preferences p JOIN p.favourites f WHERE l.id IN :ids""")
    List<ListingLink> findFavourites(Collection<Long> ids);
}
