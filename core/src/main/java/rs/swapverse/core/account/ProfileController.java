package rs.swapverse.core.account;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.core.security.SignedIn;

/** The account always comes from the session, never from the request, so nobody can reach another one. */
@RestController
@RequestMapping("/api/me")
class ProfileController {
    private final AccountService accounts;

    ProfileController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping
    Profile me(@AuthenticationPrincipal SignedIn me) {
        return accounts.profile(me.accountId());
    }

    @PatchMapping("/profile")
    Profile change(@AuthenticationPrincipal SignedIn me, @Valid @RequestBody ProfileChange change) {
        return accounts.change(me.accountId(), change);
    }
}
