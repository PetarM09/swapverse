package rs.swapverse.core.place;

import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import rs.swapverse.core.web.PageOf;

@Repository
public class PlaceRepository {
    private static final String TEXT = "unaccent(lower(name || ' ' || city))";

    private final JdbcClient db;

    PlaceRepository(JdbcClient db) {
        this.db = db;
    }

    public boolean exists(int id) {
        return db.sql("SELECT EXISTS(SELECT 1 FROM place WHERE id = ?)").param(id).query(Boolean.class).single();
    }

    /** Places with every word of the query in their name or city; names that start with it come first. */
    PageOf<Place> find(String query, int page, int size) {
        String text = query.strip();
        List<Object> words = new ArrayList<>();
        StringBuilder where = new StringBuilder("TRUE");
        for (String word : text.split("\\s+")) {
            where.append(" AND ").append(TEXT).append(" LIKE '%' || unaccent(lower(?)) || '%'");
            words.add(literal(word));
        }
        long total = db.sql("SELECT count(*) FROM place WHERE " + where).params(words).query(Long.class).single();
        List<Object> params = new ArrayList<>(words);
        params.addAll(List.of(literal(text), size, (long) page * size));
        List<Place> items = db.sql("SELECT id, name, city FROM place WHERE " + where + """
                 ORDER BY (unaccent(lower(name)) LIKE unaccent(lower(?)) || '%') DESC, (name = city) DESC, name, city
                LIMIT ? OFFSET ?""").params(params).query(Place.class).list();
        return new PageOf<>(items, page, size, total);
    }

    private static String literal(String text) {
        return text.replaceAll("([\\\\%_])", "\\\\$1");
    }
}
