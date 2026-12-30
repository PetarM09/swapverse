package rs.swapverse.core.category;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.swapverse.core.category.domain.Category;
import rs.swapverse.core.category.repo.CategoryCount;
import rs.swapverse.core.category.repo.CategoryRepository;
import rs.swapverse.core.category.web.CategoryDetailsResponse;
import rs.swapverse.core.category.web.CategoryNameResponse;
import rs.swapverse.core.category.web.CategoryResponse;
import rs.swapverse.core.common.exception.NotFoundException;

@Service
@RequiredArgsConstructor
public class CategoryService {
    private final CategoryRepository categories;

    @Transactional(readOnly = true)
    public List<CategoryResponse> tree() {
        return below(null, categories.findAllByOrderByPositionAscIdAsc(), listingsByCategory());
    }

    @Transactional(readOnly = true)
    public CategoryDetailsResponse one(String slug) {
        List<Category> all = categories.findAllByOrderByPositionAscIdAsc();
        Category category = all.stream().filter(c -> c.getSlug().equals(slug)).findFirst()
                .orElseThrow(() -> new NotFoundException("Ta kategorija ne postoji"));
        CategoryResponse response = withChildren(category, all, listingsByCategory());
        return new CategoryDetailsResponse(response.slug(), response.name(), response.listings(), response.children(),
                CategoryNameResponse.path(category));
    }

    private Map<Long, Long> listingsByCategory() {
        return categories.countActiveListings().stream()
                .collect(Collectors.toMap(CategoryCount::categoryId, CategoryCount::listings));
    }

    private static List<CategoryResponse> below(Category parent, List<Category> all, Map<Long, Long> listings) {
        return all.stream().filter(c -> Objects.equals(c.getParent(), parent)).map(c -> withChildren(c, all, listings)).toList();
    }

    private static CategoryResponse withChildren(Category category, List<Category> all, Map<Long, Long> listings) {
        List<CategoryResponse> children = below(category, all, listings);
        long total = listings.getOrDefault(category.getId(), 0L) + children.stream().mapToLong(CategoryResponse::listings).sum();
        return new CategoryResponse(category.getSlug(), category.getName(), total, children);
    }
}
