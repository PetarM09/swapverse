package rs.swapverse.messages;

import java.util.Set;

/**
 * What the owner of a listing wants for it. Amounts are in para.
 *
 * @param maxPayMinor     null for no limit
 * @param maxReceiveMinor null for no limit
 * @param maxDistanceKm   null for no limit
 */
public record MarketWish(Set<Long> categories, boolean acceptRelated, String minCondition, Long maxPayMinor,
                         Long maxReceiveMinor, Integer maxDistanceKm, Set<Long> favourites) {}
