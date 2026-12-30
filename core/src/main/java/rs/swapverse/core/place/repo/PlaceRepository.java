package rs.swapverse.core.place.repo;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import rs.swapverse.core.place.domain.Place;

@Repository
public interface PlaceRepository extends JpaRepository<Place, Integer> {
    /**
     * Places with every word in their name or city; names that start with the whole text come first.
     *
     * @param words patterns for LIKE, one per word
     */
    @Query(nativeQuery = true, value = """
            SELECT * FROM place
            WHERE unaccent(lower(name || ' ' || city)) LIKE ALL (SELECT unaccent(lower(w)) FROM unnest(:words) w)
            ORDER BY (unaccent(lower(name)) LIKE unaccent(lower(:text)) || '%') DESC, (name = city) DESC, name, city""",
            countQuery = """
            SELECT count(*) FROM place
            WHERE unaccent(lower(name || ' ' || city)) LIKE ALL (SELECT unaccent(lower(w)) FROM unnest(:words) w)""")
    Page<Place> search(String[] words, String text, Pageable page);
}
