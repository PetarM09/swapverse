package rs.swapverse.core.preference;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.core.auth.security.SignedIn;
import rs.swapverse.core.preference.web.NewWishRequest;
import rs.swapverse.core.preference.web.WishOptionResponse;
import rs.swapverse.core.preference.web.WishResponse;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class WishController {
    private final WishService wishes;

    @GetMapping("/wishes")
    public List<WishResponse> list(@AuthenticationPrincipal SignedIn me) {
        return wishes.list(me.accountId());
    }

    @GetMapping("/wishes/options")
    public List<WishOptionResponse> options(@AuthenticationPrincipal SignedIn me, @RequestParam long listing) {
        return wishes.options(me.accountId(), listing);
    }

    @PostMapping("/wishes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void add(@AuthenticationPrincipal SignedIn me, @Valid @RequestBody NewWishRequest wish) {
        wishes.add(me.accountId(), wish);
    }

    @DeleteMapping("/listings/{id}/wishes/{wantedId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal SignedIn me, @PathVariable long id, @PathVariable long wantedId) {
        wishes.delete(me.accountId(), id, wantedId);
    }
}
