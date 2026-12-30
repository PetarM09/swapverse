package rs.swapverse.core.category;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Group, kind and precise category. A listing is always in a precise one. */
@Repository
public class CategoryRepository {
    private final JdbcClient db;

    CategoryRepository(JdbcClient db) {
        this.db = db;
    }

    List<CategoryRow> all() {
        return db.sql("""
                SELECT c.id, c.parent_id, c.slug, c.name, coalesce(n.listings, 0) AS listings
                FROM category c LEFT JOIN (
                  SELECT v.category_id, count(*) AS listings
                  FROM listing l JOIN app_user u ON u.id = l.owner_id
                  JOIN listing_version v ON v.listing_id = l.id AND v.version_no = l.current_version
                  WHERE l.status = 'ACTIVE' AND u.status = 'ACTIVE' GROUP BY v.category_id
                ) n ON n.category_id = c.id
                ORDER BY c.position, c.id""").query(CategoryRow.class).list();
    }

    public boolean exists(String slug) {
        return db.sql("SELECT EXISTS(SELECT 1 FROM category WHERE slug = ?)").param(slug).query(Boolean.class).single();
    }

    /** Empty also for a group or a kind. */
    public Optional<Long> preciseId(String slug) {
        return db.sql("""
                SELECT c.id FROM category c JOIN category kind ON kind.id = c.parent_id
                WHERE c.slug = ? AND kind.parent_id IS NOT NULL""").param(slug).query(Long.class).optional();
    }
}
