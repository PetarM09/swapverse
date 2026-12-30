package rs.swapverse.core.category;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.core.category.web.CategoryDetailsResponse;
import rs.swapverse.core.category.web.CategoryResponse;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {
    private final CategoryService categories;

    @GetMapping
    public List<CategoryResponse> tree() {
        return categories.tree();
    }

    @GetMapping("/{slug}")
    public CategoryDetailsResponse one(@PathVariable String slug) {
        return categories.one(slug);
    }
}
