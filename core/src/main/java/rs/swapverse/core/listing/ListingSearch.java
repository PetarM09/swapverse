package rs.swapverse.core.listing;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import rs.swapverse.core.category.CategoryName;
import rs.swapverse.core.photo.Photo;
import rs.swapverse.core.place.Place;
import rs.swapverse.core.web.PageOf;

/** Listings for everybody: only published ones of people whose account is active. */
@Repository
class ListingSearch {
    private static final int ENOUGH_FOR_A_RANGE = 5;

    /** Between the centres of two parts of town, the same formula as in the matching engine; null without :near. */
    private static final String DISTANCE = """
             2 * 6371 * asin(sqrt(power(sin(radians(p.latitude - o.latitude) / 2), 2)
              + cos(radians(o.latitude)) * cos(radians(p.latitude)) * power(sin(radians(p.longitude - o.longitude) / 2), 2)))
            """;
    private static final String TABLES = """
             FROM listing l JOIN listing_version v ON v.listing_id = l.id AND v.version_no = l.current_version
             JOIN app_user u ON u.id = l.owner_id AND u.status = 'ACTIVE'
             JOIN user_profile r ON r.user_id = u.id JOIN place p ON p.id = r.place_id
             LEFT JOIN place o ON o.id = :near
             JOIN category c ON c.id = v.category_id
            """ + Rows.CATEGORY_JOINS;
    private static final String COLUMNS = "l.id, l.published_at, v.version_no, v.title, v.condition_code,"
            + " v.estimated_value_minor, v.courier, p.id AS place_id, p.name AS place_name, p.city AS place_city,"
            + DISTANCE + "AS distance_km," + Rows.CATEGORY_COLUMNS;

    private final JdbcClient db;

    ListingSearch(JdbcClient db) {
        this.db = db;
    }

    /** @param near the place distances are measured from, or null */
    PageOf<ListingCard> find(ListingFilter filter, Integer near) {
        Map<String, Object> params = new HashMap<>();
        String where = where(filter, params);
        long total = db.sql("SELECT count(*)" + TABLES + where).param("near", near, Types.INTEGER).params(params)
                .query(Long.class).single();
        String order = filter.sort() == ListingSort.NEAREST ? "distance_km, " : "";
        List<ListingCard> items = db.sql("SELECT " + COLUMNS + """
                , (SELECT i.photo_id FROM listing_image i WHERE i.listing_id = l.id AND i.version_no = v.version_no
                   ORDER BY i.position LIMIT 1) AS cover
                """ + TABLES + where + "ORDER BY " + order + "l.published_at DESC, l.id DESC LIMIT :size OFFSET :skip")
                .param("near", near, Types.INTEGER).params(params)
                .param("size", filter.size()).param("skip", (long) filter.page() * filter.size())
                .query(ListingSearch::card).list();
        return new PageOf<>(items, filter.page(), filter.size(), total);
    }

    /** A reserved one can be opened too, because people in its circle look at it. */
    Optional<Listing> one(long id, Integer near) {
        return db.sql("SELECT " + COLUMNS + ", v.description, u.id AS owner_id, u.first_name, u.last_name,"
                + Rows.PHOTOS_OF_VERSION + " AS photos" + TABLES + "WHERE l.id = :id AND l.status IN ('ACTIVE', 'RESERVED')")
                .param("near", near, Types.INTEGER).param("id", id)
                .query((row, n) -> new Listing(row.getLong("id"), row.getInt("version_no"), row.getString("title"),
                        row.getString("description"), Rows.category(row), Rows.condition(row),
                        row.getLong("estimated_value_minor"), row.getBoolean("courier"), Rows.photos(row),
                        new Person(row.getLong("owner_id"), row.getString("first_name"), row.getString("last_name")),
                        place(row), distance(row), Rows.time(row, "published_at"))).optional();
    }

    ValueRange valueRange(String category) {
        return db.sql("""
                SELECT count(*) AS listings, min(value) AS low_end, max(value) AS high_end,
                 percentile_disc(0.25) WITHIN GROUP (ORDER BY value) AS low,
                 percentile_disc(0.75) WITHIN GROUP (ORDER BY value) AS high
                FROM (SELECT v.estimated_value_minor AS value""" + TABLES
                + "WHERE l.status = 'ACTIVE' AND :category IN (c.slug, k.slug, g.slug)) AS similar_listings")
                .param("near", null, Types.INTEGER).param("category", category)
                .query((row, n) -> row.getLong("listings") < ENOUGH_FOR_A_RANGE
                        ? new ValueRange(row.getLong("listings"), null, null, null, null)
                        : new ValueRange(row.getLong("listings"), row.getLong("low_end"), row.getLong("low"),
                                row.getLong("high"), row.getLong("high_end"))).single();
    }

    Optional<Integer> placeOf(long accountId) {
        return db.sql("SELECT place_id FROM user_profile WHERE user_id = ? AND place_id IS NOT NULL").param(accountId)
                .query(Integer.class).optional();
    }

    private static String where(ListingFilter filter, Map<String, Object> params) {
        StringBuilder where = new StringBuilder("WHERE l.status = 'ACTIVE'");
        String[] words = filter.q().isEmpty() ? new String[0] : filter.q().split("\\s+");
        for (int i = 0; i < words.length; i++) {
            where.append(" AND v.search_text LIKE '%' || unaccent(lower(:word").append(i).append(")) || '%'");
            params.put("word" + i, words[i].replaceAll("([\\\\%_])", "\\\\$1"));
        }
        if (filter.category() != null) {
            where.append(" AND :category IN (c.slug, k.slug, g.slug)");
            params.put("category", filter.category());
        }
        if (filter.minCondition() != null) {
            where.append(" AND v.condition_code IN (:conditions)");
            params.put("conditions", Stream.of(Condition.values())
                    .filter(condition -> condition.compareTo(filter.minCondition()) <= 0).map(Enum::name).toList());
        }
        if (filter.minValue() != null) {
            where.append(" AND v.estimated_value_minor >= :minValue");
            params.put("minValue", filter.minValue());
        }
        if (filter.maxValue() != null) {
            where.append(" AND v.estimated_value_minor <= :maxValue");
            params.put("maxValue", filter.maxValue());
        }
        if (filter.maxKm() != null) {
            where.append(" AND (").append(DISTANCE).append("<= :maxKm").append(filter.courier() ? " OR v.courier)" : ")");
            params.put("maxKm", filter.maxKm());
        } else if (filter.courier()) {
            where.append(" AND v.courier");
        }
        if (filter.postedWithin() != null) {
            where.append(" AND l.published_at >= now() - make_interval(days => :days)");
            params.put("days", filter.postedWithin());
        }
        return where.append(' ').toString();
    }

    private static ListingCard card(ResultSet row, int n) throws SQLException {
        return new ListingCard(row.getLong("id"), row.getString("title"),
                new CategoryName(row.getString("category_slug"), row.getString("category_name")), Rows.condition(row),
                row.getLong("estimated_value_minor"), row.getBoolean("courier"),
                Photo.of(row.getObject("cover", UUID.class)), place(row), distance(row),
                Rows.time(row, "published_at"));
    }

    private static Place place(ResultSet row) throws SQLException {
        return new Place(row.getInt("place_id"), row.getString("place_name"), row.getString("place_city"));
    }

    private static Double distance(ResultSet row) throws SQLException {
        double km = row.getDouble("distance_km");
        return row.wasNull() ? null : Math.round(km * 10) / 10.0;
    }
}
