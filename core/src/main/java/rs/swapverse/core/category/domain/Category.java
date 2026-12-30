package rs.swapverse.core.category.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import rs.swapverse.core.common.domain.BaseEntity;

/** Group, kind or precise category. A listing is always in a precise one. */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "category")
public class Category extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Category parent;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String slug;

    @Column(nullable = false)
    private int position;

    /** From the group down to this category. */
    public List<Category> path() {
        Deque<Category> path = new ArrayDeque<>();
        for (Category category = this; category != null; category = category.getParent()) {
            path.addFirst(category);
        }
        return List.copyOf(path);
    }
}
