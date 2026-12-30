package rs.swapverse.core.category;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.core.web.ApiException;

@RestController
@RequestMapping("/api/categories")
class CategoryController {
    private final CategoryRepository categories;

    CategoryController(CategoryRepository categories) {
        this.categories = categories;
    }

    @GetMapping
    List<Category> tree() {
        return below(null, categories.all());
    }

    @GetMapping("/{slug}")
    CategoryDetails one(@PathVariable String slug) {
        List<CategoryRow> all = categories.all();
        CategoryRow row = all.stream().filter(c -> c.slug().equals(slug)).findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Ta kategorija ne postoji"));
        Category category = withChildren(row, all);
        return new CategoryDetails(row.slug(), row.name(), category.listings(), category.children(), path(row, all));
    }

    private static List<Category> below(Long parentId, List<CategoryRow> all) {
        return all.stream().filter(c -> Objects.equals(c.parentId(), parentId)).map(c -> withChildren(c, all)).toList();
    }

    private static Category withChildren(CategoryRow row, List<CategoryRow> all) {
        List<Category> children = below(row.id(), all);
        long listings = row.listings() + children.stream().mapToLong(Category::listings).sum();
        return new Category(row.slug(), row.name(), listings, children);
    }

    private static List<CategoryName> path(CategoryRow last, List<CategoryRow> all) {
        Map<Long, CategoryRow> byId = all.stream().collect(Collectors.toMap(CategoryRow::id, Function.identity()));
        Deque<CategoryName> path = new ArrayDeque<>();
        for (CategoryRow c = last; c != null; c = c.parentId() == null ? null : byId.get(c.parentId())) {
            path.addFirst(new CategoryName(c.slug(), c.name()));
        }
        return List.copyOf(path);
    }
}
