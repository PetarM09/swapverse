package rs.swapverse.core.preference;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.core.auth.security.SignedIn;
import rs.swapverse.core.preference.web.ChangePreferencesRequest;
import rs.swapverse.core.preference.web.PreferencesResponse;

@RestController
@RequestMapping("/api/me/listings/{id}/preferences")
@RequiredArgsConstructor
public class PreferenceController {
    private final PreferenceService preferences;

    @GetMapping
    public PreferencesResponse get(@AuthenticationPrincipal SignedIn me, @PathVariable long id) {
        return preferences.get(me.accountId(), id);
    }

    @PutMapping
    public PreferencesResponse change(@AuthenticationPrincipal SignedIn me, @PathVariable long id,
                                      @Valid @RequestBody ChangePreferencesRequest change) {
        return preferences.change(me.accountId(), id, change);
    }
}
