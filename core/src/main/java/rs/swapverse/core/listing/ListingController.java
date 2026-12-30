package rs.swapverse.core.listing;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.core.category.CategoryRepository;
import rs.swapverse.core.place.PlaceRepository;
import rs.swapverse.core.security.SignedIn;
import rs.swapverse.core.web.ApiException;
import rs.swapverse.core.web.PageOf;

/** What everybody can see, with or without an account; {@code me} is null for a guest. */
@RestController
@RequestMapping("/api/listings")
class ListingController {
    private final ListingSearch search;
    private final CategoryRepository categories;
    private final PlaceRepository places;

    ListingController(ListingSearch search, CategoryRepository categories, PlaceRepository places) {
        this.search = search;
        this.categories = categories;
        this.places = places;
    }

    @GetMapping
    PageOf<ListingCard> find(@AuthenticationPrincipal SignedIn me, @Valid ListingFilter filter) {
        if (filter.category() != null) {
            checkCategory(filter.category());
        }
        Integer near = measuredFrom(filter.near(), me);
        if (near == null && (filter.maxKm() != null || filter.sort() == ListingSort.NEAREST)) {
            throw ApiException.invalid("near", "Izaberi deo grada od kog se meri");
        }
        return search.find(filter, near);
    }

    @GetMapping("/value-range")
    ValueRange valueRange(@RequestParam
            @Pattern(regexp = "[a-z0-9-]*", message = "Ta kategorija ne postoji") String category) {
        checkCategory(category);
        return search.valueRange(category);
    }

    @GetMapping("/{id}")
    Listing get(@AuthenticationPrincipal SignedIn me, @PathVariable long id, @RequestParam(required = false) Integer near) {
        return search.one(id, measuredFrom(near, me))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Taj oglas ne postoji"));
    }

    private Integer measuredFrom(Integer near, SignedIn me) {
        if (near != null && !places.exists(near)) {
            throw ApiException.invalid("near", "Izaberi deo grada iz spiska");
        }
        return near != null || me == null ? near : search.placeOf(me.accountId()).orElse(null);
    }

    private void checkCategory(String slug) {
        if (!categories.exists(slug)) {
            throw ApiException.invalid("category", "Ta kategorija ne postoji");
        }
    }
}
