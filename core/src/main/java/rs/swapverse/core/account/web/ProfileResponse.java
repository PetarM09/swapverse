package rs.swapverse.core.account.web;

import java.time.Instant;
import rs.swapverse.core.account.domain.Account;
import rs.swapverse.core.account.domain.Profile;
import rs.swapverse.core.account.domain.Role;
import rs.swapverse.core.place.web.PlaceResponse;

/** A person as they see themselves; place and distance are null until chosen. */
public record ProfileResponse(long id, String firstName, String lastName, Role role, String email, String about,
                              PlaceResponse place, Short maxDistanceKm, Instant joinedAt) {
    public static ProfileResponse of(Account account, Profile profile) {
        return new ProfileResponse(account.getId(), account.getFirstName(), account.getLastName(), account.getRole(),
                account.getEmail(), profile.getAbout() == null ? "" : profile.getAbout(),
                profile.getPlace() == null ? null : PlaceResponse.of(profile.getPlace()), profile.getMaxDistanceKm(),
                account.getCreatedAt());
    }
}
