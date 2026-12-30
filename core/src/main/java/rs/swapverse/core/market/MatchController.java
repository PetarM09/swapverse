package rs.swapverse.core.market;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.core.auth.security.SignedIn;
import rs.swapverse.core.market.web.MatchesResponse;
import rs.swapverse.core.market.web.PreviewRequest;

/** How many listings fit one of mine, and which are the best. */
@RestController
@RequestMapping("/api/me/listings/{id}")
@RequiredArgsConstructor
public class MatchController {
    private static final String SIZE = "Od 0 do 20";

    private final MatchService matches;

    @GetMapping("/matches")
    public MatchesResponse matches(@AuthenticationPrincipal SignedIn me, @PathVariable long id,
                                   @RequestParam(defaultValue = "5") @Min(value = 0, message = SIZE)
                                   @Max(value = 20, message = SIZE) int size) {
        return matches.matches(me.accountId(), id, size);
    }

    /** A POST only because of the body: nothing is saved. */
    @PostMapping("/preferences/preview")
    public MatchesResponse preview(@AuthenticationPrincipal SignedIn me, @PathVariable long id,
                                   @RequestParam(defaultValue = "5") @Min(value = 0, message = SIZE)
                                   @Max(value = 20, message = SIZE) int size,
                                   @Valid @RequestBody PreviewRequest wants) {
        return matches.preview(me.accountId(), id, wants, size);
    }
}
