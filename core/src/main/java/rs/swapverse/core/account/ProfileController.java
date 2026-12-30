package rs.swapverse.core.account;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.core.account.web.ChangeProfileRequest;
import rs.swapverse.core.account.web.ProfileResponse;
import rs.swapverse.core.auth.security.SignedIn;

/** The account always comes from the session, never from the request, so nobody can reach another one. */
@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class ProfileController {
    private final ProfileService profiles;

    @GetMapping
    public ProfileResponse me(@AuthenticationPrincipal SignedIn me) {
        return profiles.get(me.accountId());
    }

    @PatchMapping("/profile")
    public ProfileResponse change(@AuthenticationPrincipal SignedIn me, @Valid @RequestBody ChangeProfileRequest change) {
        return profiles.change(me.accountId(), change);
    }
}
