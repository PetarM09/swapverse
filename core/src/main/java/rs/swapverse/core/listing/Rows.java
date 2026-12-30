package rs.swapverse.core.listing;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import rs.swapverse.core.category.CategoryName;
import rs.swapverse.core.photo.Photo;

/** Parts of a row that several queries have in common. */
final class Rows {
    /** The names of the three levels for {@link #category}; the precise category is in {@code c}. */
    static final String CATEGORY_COLUMNS = """
             g.slug AS group_slug, g.name AS group_name, k.slug AS kind_slug, k.name AS kind_name,
             c.slug AS category_slug, c.name AS category_name
            """;
    static final String CATEGORY_JOINS = """
             LEFT JOIN category k ON k.id = c.parent_id LEFT JOIN category g ON g.id = k.parent_id
            """;
    static final String PHOTOS_OF_VERSION = """
             ARRAY(SELECT i.photo_id FROM listing_image i
                   WHERE i.listing_id = v.listing_id AND i.version_no = v.version_no ORDER BY i.position)
            """;

    private Rows() {}

    static List<CategoryName> category(ResultSet row) throws SQLException {
        if (row.getString("category_slug") == null) {
            return List.of();
        }
        return List.of(new CategoryName(row.getString("group_slug"), row.getString("group_name")),
                new CategoryName(row.getString("kind_slug"), row.getString("kind_name")),
                new CategoryName(row.getString("category_slug"), row.getString("category_name")));
    }

    static List<Photo> photos(ResultSet row) throws SQLException {
        Array ids = row.getArray("photos");
        return Stream.of((UUID[]) ids.getArray()).map(Photo::of).toList();
    }

    static Condition condition(ResultSet row) throws SQLException {
        String code = row.getString("condition_code");
        return code == null ? null : Condition.valueOf(code);
    }

    static Instant time(ResultSet row, String column) throws SQLException {
        OffsetDateTime time = row.getObject(column, OffsetDateTime.class);
        return time == null ? null : time.toInstant();
    }
}
