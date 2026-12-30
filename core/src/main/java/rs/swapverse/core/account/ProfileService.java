package rs.swapverse.core.account;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.swapverse.core.account.domain.Account;
import rs.swapverse.core.account.domain.Profile;
import rs.swapverse.core.account.repo.AccountRepository;
import rs.swapverse.core.account.repo.ProfileRepository;
import rs.swapverse.core.account.web.ChangeProfileRequest;
import rs.swapverse.core.account.web.ProfileResponse;
import rs.swapverse.core.common.exception.ValidationException;
import rs.swapverse.core.market.MarketFeed;
import rs.swapverse.core.place.repo.PlaceRepository;

@Service
@RequiredArgsConstructor
public class ProfileService {
    private final AccountRepository accounts;
    private final ProfileRepository profiles;
    private final PlaceRepository places;
    private final MarketFeed market;

    @Transactional(readOnly = true)
    public ProfileResponse get(long accountId) {
        return ProfileResponse.of(accounts.findById(accountId).orElseThrow(), profile(accountId));
    }

    @Transactional
    public ProfileResponse change(long accountId, ChangeProfileRequest change) {
        Account account = accounts.findById(accountId).orElseThrow();
        Profile profile = profiles.save(profile(accountId));
        if (change.firstName() != null) {
            account.setFirstName(change.firstName());
        }
        if (change.lastName() != null) {
            account.setLastName(change.lastName());
        }
        if (change.about() != null) {
            profile.setAbout(change.about());
        }
        if (change.placeId() != null) {
            profile.setPlace(places.findById(change.placeId())
                    .orElseThrow(() -> new ValidationException("placeId", "Izaberi deo grada iz spiska")));
            market.ownerMoved(accountId);
        }
        if (change.maxDistanceKm() != null) {
            profile.setMaxDistanceKm(change.maxDistanceKm().shortValue());
        }
        return ProfileResponse.of(account, profile);
    }

    private Profile profile(long accountId) {
        return profiles.findById(accountId).orElseGet(() -> new Profile(accountId));
    }
}
