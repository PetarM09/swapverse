package rs.swapverse.core.listing;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Listings for their owners. Every query asks for the owner too, so somebody else's listing is never found. */
@Repository
class ListingRepository {
    private static final String MINE = "SELECT l.id, l.status, l.current_version, l.created_at, l.published_at,"
            + Rows.CATEGORY_COLUMNS + """
            , coalesce(d.title, v.title) AS title, coalesce(d.description, v.description) AS description,
             coalesce(d.condition_code, v.condition_code) AS condition_code,
             coalesce(d.estimated_value_minor, v.estimated_value_minor) AS value_minor,
             coalesce(d.courier, v.courier) AS courier, coalesce(d.updated_at, v.created_at) AS changed_at,
             coalesce(d.photo_ids,""" + Rows.PHOTOS_OF_VERSION + """
            ) AS photos
            FROM listing l LEFT JOIN listing_draft d ON d.listing_id = l.id
             LEFT JOIN listing_version v ON v.listing_id = l.id AND v.version_no = l.current_version
             LEFT JOIN category c ON c.id = coalesce(d.category_id, v.category_id)
            """ + Rows.CATEGORY_JOINS;

    private final JdbcClient db;

    ListingRepository(JdbcClient db) {
        this.db = db;
    }

    /** Other changes of this listing wait until the transaction ends. */
    boolean lock(long ownerId, long id) {
        return db.sql("SELECT id FROM listing WHERE id = ? AND owner_id = ? FOR UPDATE").params(id, ownerId)
                .query(Long.class).optional().isPresent();
    }

    Optional<MyListing> find(long ownerId, long id) {
        return db.sql(MINE + "WHERE l.id = ? AND l.owner_id = ?").params(id, ownerId)
                .query(ListingRepository::mine).optional();
    }

    List<MyListing> find(long ownerId, Collection<ListingStatus> statuses, int page, int size) {
        return db.sql(MINE + """
                WHERE l.owner_id = :owner AND l.status IN (:statuses)
                ORDER BY l.created_at DESC, l.id DESC LIMIT :size OFFSET :skip""")
                .param("owner", ownerId).param("statuses", statuses.stream().map(Enum::name).toList())
                .param("size", size).param("skip", (long) page * size).query(ListingRepository::mine).list();
    }

    Map<ListingStatus, Long> count(long ownerId) {
        Map<ListingStatus, Long> counts = new EnumMap<>(ListingStatus.class);
        for (ListingStatus status : ListingStatus.values()) {
            counts.put(status, 0L);
        }
        db.sql("SELECT status, count(*) AS listings FROM listing WHERE owner_id = ? GROUP BY status").param(ownerId)
                .query((ResultSet row) -> {
                    counts.put(ListingStatus.valueOf(row.getString("status")), row.getLong("listings"));
                });
        return counts;
    }

    long createDraft(long ownerId) {
        long id = db.sql("INSERT INTO listing(owner_id) VALUES (?) RETURNING id").param(ownerId).query(Long.class).single();
        db.sql("INSERT INTO listing_draft(listing_id) VALUES (?)").param(id).update();
        return id;
    }

    void saveDraft(long id, Content content, Long categoryId) {
        db.sql("""
                UPDATE listing_draft SET title = :title, description = :description, category_id = :category,
                 condition_code = :condition, estimated_value_minor = :value, courier = :courier,
                 photo_ids = string_to_array(:photos, ',')::uuid[], updated_at = now()
                WHERE listing_id = :id""")
                .param("id", id).param("title", content.title()).param("description", content.description())
                .param("category", categoryId, Types.BIGINT)
                .param("condition", content.condition() == null ? null : content.condition().name(), Types.VARCHAR)
                .param("value", content.valueMinor(), Types.BIGINT).param("courier", content.courier())
                .param("photos", joined(content.photos())).update();
    }

    /** The draft goes with it, its photos have to be deleted before. */
    void delete(long id) {
        db.sql("DELETE FROM listing WHERE id = ?").param(id).update();
    }

    void addVersion(long id, int version, Content content, long categoryId) {
        db.sql("""
                INSERT INTO listing_version(listing_id, version_no, category_id, title, description, condition_code,
                                            estimated_value_minor, courier, search_text)
                SELECT :id, :version, c.id, :title, :description, :condition, :value, :courier,
                 unaccent(lower(concat_ws(' ', :title::text, :description::text, c.name, k.name, g.name)))
                FROM category c""" + Rows.CATEGORY_JOINS + "WHERE c.id = :category")
                .param("id", id).param("version", version).param("title", content.title())
                .param("description", content.description()).param("condition", content.condition().name())
                .param("value", content.valueMinor()).param("courier", content.courier())
                .param("category", categoryId).update();
        db.sql("""
                INSERT INTO listing_image(listing_id, version_no, photo_id, position)
                SELECT :id, :version, photo, position - 1
                FROM unnest(string_to_array(:photos, ',')::uuid[]) WITH ORDINALITY AS p(photo, position)""")
                .param("id", id).param("version", version).param("photos", joined(content.photos())).update();
        db.sql("UPDATE listing SET current_version = ? WHERE id = ?").params(version, id).update();
    }

    void publish(long id) {
        db.sql("UPDATE listing SET status = 'ACTIVE', published_at = now() WHERE id = ?").param(id).update();
        db.sql("DELETE FROM listing_draft WHERE listing_id = ?").param(id).update();
    }

    void changeStatus(long id, ListingStatus status) {
        db.sql("UPDATE listing SET status = ? WHERE id = ?").params(status.name(), id).update();
    }

    List<ListingVersion> versions(long id) {
        return db.sql("""
                SELECT v.version_no, v.created_at, v.title, v.description, v.condition_code, v.estimated_value_minor,
                 v.courier,""" + Rows.CATEGORY_COLUMNS + "," + Rows.PHOTOS_OF_VERSION + """
                 AS photos FROM listing_version v JOIN category c ON c.id = v.category_id
                """ + Rows.CATEGORY_JOINS + "WHERE v.listing_id = ? ORDER BY v.version_no DESC")
                .param(id).query((row, n) -> new ListingVersion(row.getInt("version_no"), Rows.time(row, "created_at"),
                        row.getString("title"), row.getString("description"), Rows.category(row), Rows.condition(row),
                        row.getLong("estimated_value_minor"), row.getBoolean("courier"), Rows.photos(row))).list();
    }

    boolean ownerHasPlace(long ownerId) {
        return db.sql("SELECT EXISTS(SELECT 1 FROM user_profile WHERE user_id = ? AND place_id IS NOT NULL)")
                .param(ownerId).query(Boolean.class).single();
    }

    private static MyListing mine(ResultSet row, int n) throws SQLException {
        return new MyListing(row.getLong("id"), ListingStatus.valueOf(row.getString("status")),
                row.getObject("current_version", Integer.class), row.getString("title"), row.getString("description"),
                Rows.category(row), Rows.condition(row), row.getObject("value_minor", Long.class),
                row.getBoolean("courier"), Rows.photos(row), Rows.time(row, "created_at"),
                Rows.time(row, "published_at"), Rows.time(row, "changed_at"));
    }

    private static String joined(List<UUID> ids) {
        return ids.stream().map(UUID::toString).collect(Collectors.joining(","));
    }
}
