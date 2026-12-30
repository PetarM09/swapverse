package rs.swapverse.core.listing;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.core.auth.security.SignedIn;
import rs.swapverse.core.common.web.PageResponse;
import rs.swapverse.core.listing.web.ListingCardResponse;
import rs.swapverse.core.listing.web.ListingFilter;
import rs.swapverse.core.listing.web.ListingResponse;
import rs.swapverse.core.listing.web.ValueRangeResponse;

/** What everybody can see, with or without an account; {@code me} is null for a guest. */
@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class ListingController {
    private final ListingService listings;

    @GetMapping
    public PageResponse<ListingCardResponse> find(@AuthenticationPrincipal SignedIn me, @Valid ListingFilter filter) {
        return listings.find(me, filter);
    }

    @GetMapping("/value-range")
    public ValueRangeResponse valueRange(@RequestParam
            @Pattern(regexp = "[a-z0-9-]*", message = "Ta kategorija ne postoji") String category) {
        return listings.valueRange(category);
    }

    @GetMapping("/{id}")
    public ListingResponse get(@AuthenticationPrincipal SignedIn me, @PathVariable long id,
                               @RequestParam(required = false) Integer near) {
        return listings.get(me, id, near);
    }
}
