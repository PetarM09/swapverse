package rs.swapverse.core.market.repo;

import java.math.BigDecimal;
import rs.swapverse.core.listing.domain.Condition;
import rs.swapverse.core.listing.domain.ListingStatus;

/** A published listing with what its owner wants, without the lists. */
public record MarketRow(Long id, Long ownerId, ListingStatus status, Long categoryId, Condition condition, long valueMinor,
                        boolean courier, BigDecimal latitude, BigDecimal longitude, boolean acceptRelated, Condition minCondition,
                        long maxPayMinor, Long maxReceiveMinor, int maxDistanceKm) {}
