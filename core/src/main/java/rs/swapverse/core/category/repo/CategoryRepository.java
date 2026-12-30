package rs.swapverse.core.category.repo;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import rs.swapverse.core.category.domain.Category;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findAllByOrderByPositionAscIdAsc();

    boolean existsBySlug(String slug);

    /** Empty also for a group or a kind. */
    @Query("SELECT c FROM Category c JOIN c.parent kind JOIN kind.parent WHERE c.slug = :slug")
    Optional<Category> findPreciseBySlug(String slug);

    @Query("SELECT c FROM Category c JOIN c.parent kind JOIN kind.parent WHERE c.slug IN :slugs")
    List<Category> findAllPreciseBySlugIn(Collection<String> slugs);

    @Query("""
            SELECT new rs.swapverse.core.category.repo.CategoryCount(v.category.id, count(l))
            FROM Listing l JOIN l.version v JOIN l.owner o
            WHERE l.status = ListingStatus.ACTIVE AND o.status = AccountStatus.ACTIVE
            GROUP BY v.category.id""")
    List<CategoryCount> countActiveListings();
}
