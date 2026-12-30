package rs.swapverse.core.photo;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Whoever changes photos of a listing first locks that listing, so a photo is not put on it and deleted at once. */
@Repository
class PhotoRepository {
    private static final String UNUSED = """
             NOT EXISTS (SELECT 1 FROM listing_image i WHERE i.photo_id = p.id)
             AND NOT EXISTS (SELECT 1 FROM listing_draft d WHERE d.listing_id = p.listing_id AND p.id = ANY(d.photo_ids))
            """;
    private static final String OLD = " p.created_at < now() - interval '1 day' ";

    private final JdbcClient db;

    PhotoRepository(JdbcClient db) {
        this.db = db;
    }

    /** False if the listing is gone. */
    boolean lockListing(long listingId) {
        return db.sql("SELECT id FROM listing WHERE id = ? FOR UPDATE").param(listingId).query(Long.class).optional().isPresent();
    }

    void add(UUID id, long listingId) {
        db.sql("INSERT INTO photo(id, listing_id) VALUES (?, ?)").params(id, listingId).update();
    }

    int countUnused(long listingId) {
        return db.sql("SELECT count(*) FROM photo p WHERE p.listing_id = ? AND" + UNUSED)
                .param(listingId).query(Integer.class).single();
    }

    List<UUID> ofListing(long listingId) {
        return db.sql("SELECT id FROM photo WHERE listing_id = ?").param(listingId).query(UUID.class).list();
    }

    List<UUID> deleteAll(long listingId) {
        return db.sql("DELETE FROM photo WHERE listing_id = ? RETURNING id").param(listingId).query(UUID.class).list();
    }

    List<Long> listingsWithOldUnused() {
        return db.sql("SELECT DISTINCT p.listing_id FROM photo p WHERE" + OLD + "AND" + UNUSED).query(Long.class).list();
    }

    List<UUID> deleteOldUnused(long listingId) {
        return db.sql("DELETE FROM photo p WHERE p.listing_id = ? AND" + OLD + "AND" + UNUSED + "RETURNING p.id")
                .param(listingId).query(UUID.class).list();
    }
}
