package rs.swapverse.core.listing;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import rs.swapverse.core.auth.security.SignedIn;
import rs.swapverse.core.listing.domain.ListingStatus;
import rs.swapverse.core.listing.web.ChangeDraftRequest;
import rs.swapverse.core.listing.web.ListingVersionResponse;
import rs.swapverse.core.listing.web.MyListingPageResponse;
import rs.swapverse.core.listing.web.MyListingResponse;
import rs.swapverse.core.listing.web.NewVersionRequest;
import rs.swapverse.core.photo.web.PhotoResponse;

/** The owner is always the person who is signed in; somebody else's listing is not found. */
@RestController
@RequestMapping("/api/me/listings")
@RequiredArgsConstructor
public class MyListingController {
    private final MyListingService listings;

    @GetMapping
    public MyListingPageResponse list(@AuthenticationPrincipal SignedIn me,
                       @RequestParam(defaultValue = "") Set<ListingStatus> status,
                       @RequestParam(defaultValue = "0") @Min(value = 0, message = "Najmanje 0") int page,
                       @RequestParam(defaultValue = "20") @Min(value = 1, message = "Od 1 do 50")
                       @Max(value = 50, message = "Od 1 do 50") int size) {
        return listings.list(me.accountId(), status, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MyListingResponse create(@AuthenticationPrincipal SignedIn me, @Valid @RequestBody ChangeDraftRequest draft) {
        return listings.createDraft(me.accountId(), draft);
    }

    @GetMapping("/{id}")
    public MyListingResponse get(@AuthenticationPrincipal SignedIn me, @PathVariable long id) {
        return listings.get(me.accountId(), id);
    }

    @PatchMapping("/{id}")
    public MyListingResponse change(@AuthenticationPrincipal SignedIn me, @PathVariable long id, @Valid @RequestBody ChangeDraftRequest change) {
        return listings.changeDraft(me.accountId(), id, change);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal SignedIn me, @PathVariable long id) {
        listings.deleteDraft(me.accountId(), id);
    }

    @PostMapping(path = "/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PhotoResponse addPhoto(@AuthenticationPrincipal SignedIn me, @PathVariable long id, @RequestParam MultipartFile photo)
            throws IOException {
        return listings.addPhoto(me.accountId(), id, photo.getBytes());
    }

    @PostMapping("/{id}/publish")
    public MyListingResponse publish(@AuthenticationPrincipal SignedIn me, @PathVariable long id) {
        return listings.publish(me.accountId(), id);
    }

    @PostMapping("/{id}/pause")
    public MyListingResponse pause(@AuthenticationPrincipal SignedIn me, @PathVariable long id) {
        return listings.pause(me.accountId(), id);
    }

    @PostMapping("/{id}/resume")
    public MyListingResponse resume(@AuthenticationPrincipal SignedIn me, @PathVariable long id) {
        return listings.resume(me.accountId(), id);
    }

    @PostMapping("/{id}/withdraw")
    public MyListingResponse withdraw(@AuthenticationPrincipal SignedIn me, @PathVariable long id) {
        return listings.withdraw(me.accountId(), id);
    }

    @GetMapping("/{id}/versions")
    public List<ListingVersionResponse> versions(@AuthenticationPrincipal SignedIn me, @PathVariable long id) {
        return listings.versions(me.accountId(), id);
    }

    @PostMapping("/{id}/versions")
    public MyListingResponse addVersion(@AuthenticationPrincipal SignedIn me, @PathVariable long id, @Valid @RequestBody NewVersionRequest change) {
        return listings.addVersion(me.accountId(), id, change);
    }
}
