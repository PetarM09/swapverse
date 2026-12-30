package rs.swapverse.core.listing.repo;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.data.jpa.domain.Specification;
import rs.swapverse.core.account.domain.AccountStatus;
import rs.swapverse.core.category.domain.Category;
import rs.swapverse.core.common.domain.SearchText;
import rs.swapverse.core.listing.domain.Condition;
import rs.swapverse.core.listing.domain.Listing;
import rs.swapverse.core.listing.domain.ListingStatus;
import rs.swapverse.core.listing.domain.ListingVersion;
import rs.swapverse.core.listing.web.ListingFilter;
import rs.swapverse.core.listing.web.ListingSort;
import rs.swapverse.core.place.domain.Place;

/** The public search as one query, with only the conditions a person asked for. */
public final class ListingSpecifications {
    private ListingSpecifications() {}

    /** @param near the place distances are measured from, or null */
    public static Specification<Listing> matching(ListingFilter filter, Place near) {
        return (listing, query, cb) -> {
            Join<Listing, ListingVersion> version = listing.join("version");
            List<Predicate> all = new ArrayList<>();
            all.add(cb.equal(listing.get("status"), ListingStatus.ACTIVE));
            all.add(cb.equal(listing.join("owner").get("status"), AccountStatus.ACTIVE));
            for (String word : SearchText.words(filter.q())) {
                all.add(cb.like(version.get("searchText"),
                        cb.function("unaccent", String.class, cb.lower(cb.literal("%" + word + "%"))), '\\'));
            }
            if (filter.category() != null) {
                all.add(inCategory(version, filter.category(), cb));
            }
            if (filter.minCondition() != null) {
                all.add(version.get("condition").in(Stream.of(Condition.values())
                        .filter(condition -> condition.compareTo(filter.minCondition()) <= 0).toList()));
            }
            Path<Long> value = version.get("valueMinor");
            if (filter.minValue() != null) {
                all.add(cb.ge(value, filter.minValue()));
            }
            if (filter.maxValue() != null) {
                all.add(cb.le(value, filter.maxValue()));
            }
            Expression<Double> distance = near == null ? null : distance(listing, near, cb);
            Predicate sent = cb.isTrue(version.get("courier"));
            if (filter.maxKm() != null) {
                Predicate close = cb.le(distance, filter.maxKm().doubleValue());
                all.add(filter.courier() ? cb.or(close, sent) : close);
            } else if (filter.courier()) {
                all.add(sent);
            }
            if (filter.postedWithin() != null) {
                all.add(cb.greaterThanOrEqualTo(listing.get("publishedAt"), Instant.now().minus(Duration.ofDays(filter.postedWithin()))));
            }
            query.orderBy(Stream.concat(filter.sort() == ListingSort.NEAREST ? Stream.of(cb.asc(distance)) : Stream.empty(),
                    Stream.of(cb.desc(listing.get("publishedAt")), cb.desc(listing.get("id")))).toList());
            return cb.and(all.toArray(Predicate[]::new));
        };
    }

    /** Of any level: the category itself or one above it has this slug. */
    private static Predicate inCategory(Join<Listing, ListingVersion> version, String slug, CriteriaBuilder cb) {
        Join<ListingVersion, Category> precise = version.join("category");
        Join<Category, Category> kind = precise.join("parent", JoinType.LEFT);
        Join<Category, Category> group = kind.join("parent", JoinType.LEFT);
        return cb.or(cb.equal(precise.get("slug"), slug), cb.equal(kind.get("slug"), slug), cb.equal(group.get("slug"), slug));
    }

    private static Expression<Double> distance(Root<Listing> listing, Place near, CriteriaBuilder cb) {
        Path<Place> place = listing.join("ownerProfile").join("place");
        return cb.function("distance_km", Double.class, place.get("latitude"), place.get("longitude"),
                cb.literal(near.getLatitude()), cb.literal(near.getLongitude()));
    }
}
