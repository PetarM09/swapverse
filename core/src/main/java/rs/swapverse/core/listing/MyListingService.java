package rs.swapverse.core.listing;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import rs.swapverse.core.account.repo.AccountRepository;
import rs.swapverse.core.account.repo.ProfileRepository;
import rs.swapverse.core.category.domain.Category;
import rs.swapverse.core.category.repo.CategoryRepository;
import rs.swapverse.core.common.exception.ApiException;
import rs.swapverse.core.common.exception.ConflictException;
import rs.swapverse.core.common.exception.FieldProblem;
import rs.swapverse.core.common.exception.NotFoundException;
import rs.swapverse.core.common.exception.ValidationException;
import rs.swapverse.core.listing.domain.Listing;
import rs.swapverse.core.listing.domain.ListingContent;
import rs.swapverse.core.listing.domain.ListingDraft;
import rs.swapverse.core.listing.domain.ListingStatus;
import rs.swapverse.core.listing.domain.ListingVersion;
import rs.swapverse.core.listing.repo.ListingDraftRepository;
import rs.swapverse.core.listing.repo.ListingRepository;
import rs.swapverse.core.listing.repo.ListingVersionRepository;
import rs.swapverse.core.listing.repo.StatusCount;
import rs.swapverse.core.listing.web.ChangeDraftRequest;
import rs.swapverse.core.listing.web.ListingVersionResponse;
import rs.swapverse.core.listing.web.MyListingPageResponse;
import rs.swapverse.core.listing.web.MyListingResponse;
import rs.swapverse.core.listing.web.NewVersionRequest;
import rs.swapverse.core.photo.PhotoService;
import rs.swapverse.core.photo.web.PhotoResponse;

/** What an owner can do with a listing. Each change first locks the listing and then checks its status. */
@Service
@RequiredArgsConstructor
public class MyListingService {
    private static final Set<ListingStatus> CHANGEABLE = EnumSet.of(ListingStatus.ACTIVE, ListingStatus.PAUSED);
    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final ListingRepository listings;
    private final ListingDraftRepository drafts;
    private final ListingVersionRepository versions;
    private final CategoryRepository categories;
    private final AccountRepository accounts;
    private final ProfileRepository profiles;
    private final PhotoService photos;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public MyListingPageResponse list(long owner, Set<ListingStatus> statuses, int page, int size) {
        Set<ListingStatus> wanted = statuses.isEmpty() ? EnumSet.allOf(ListingStatus.class) : statuses;
        Page<Listing> found = listings.findAllByOwnerIdAndStatusIn(owner, wanted, PageRequest.of(page, size, NEWEST));
        Map<Long, ListingDraft> draftsById = drafts.findAllById(found.map(Listing::getId)).stream()
                .collect(Collectors.toMap(ListingDraft::getListingId, Function.identity()));
        List<MyListingResponse> items = found.stream().map(listing -> listing.getStatus() == ListingStatus.DRAFT
                ? MyListingResponse.of(listing, draftsById.get(listing.getId()))
                : MyListingResponse.of(listing, listing.getVersion())).toList();
        return new MyListingPageResponse(items, page, size, found.getTotalElements(), countByStatus(owner));
    }

    @Transactional(readOnly = true)
    public MyListingResponse get(long owner, long id) {
        return response(find(owner, id));
    }

    @Transactional(readOnly = true)
    public List<ListingVersionResponse> versions(long owner, long id) {
        find(owner, id);
        return versions.findAllOfListing(id).stream().map(ListingVersionResponse::of).toList();
    }

    @Transactional
    public MyListingResponse createDraft(long owner, ChangeDraftRequest change) {
        Listing listing = listings.save(new Listing(accounts.getReferenceById(owner)));
        return fill(listing, drafts.save(new ListingDraft(listing.getId())), change);
    }

    @Transactional
    public MyListingResponse changeDraft(long owner, long id, ChangeDraftRequest change) {
        Listing listing = locked(owner, id, EnumSet.of(ListingStatus.DRAFT));
        return fill(listing, draft(id), change);
    }

    @Transactional
    public void deleteDraft(long owner, long id) {
        Listing listing = locked(owner, id, EnumSet.of(ListingStatus.DRAFT));
        photos.deleteAll(id);
        drafts.delete(draft(id));
        listings.delete(listing);
    }

    @Transactional
    public MyListingResponse publish(long owner, long id) {
        Listing listing = locked(owner, id, EnumSet.of(ListingStatus.DRAFT));
        ListingDraft draft = draft(id);
        ListingContent content = draft.content();
        List<FieldProblem> missing = missing(content);
        if (profiles.findById(owner).map(profile -> profile.getPlace() == null).orElse(true)) {
            missing.add(new FieldProblem("place", "Izaberi svoj deo grada u profilu"));
        }
        refuse(missing);
        ListingVersion first = saveVersion(listing, 1, content);
        listing.publish(first, Instant.now().truncatedTo(ChronoUnit.MICROS));
        drafts.delete(draft);
        return MyListingResponse.of(listing, first);
    }

    @Transactional
    public MyListingResponse addVersion(long owner, long id, NewVersionRequest change) {
        Listing listing = locked(owner, id, CHANGEABLE);
        if (!listing.getVersionNo().equals(change.basedOn())) {
            throw changed(listing.getStatus());
        }
        ListingContent content = change.content();
        refuse(missing(content));
        if (content.equals(listing.getVersion().content())) {
            return MyListingResponse.of(listing, listing.getVersion());
        }
        ListingVersion next = saveVersion(listing, listing.getVersionNo() + 1, content);
        listing.show(next);
        return MyListingResponse.of(listing, next);
    }

    @Transactional
    public MyListingResponse pause(long owner, long id) {
        return move(owner, id, EnumSet.of(ListingStatus.ACTIVE), ListingStatus.PAUSED);
    }

    @Transactional
    public MyListingResponse resume(long owner, long id) {
        return move(owner, id, EnumSet.of(ListingStatus.PAUSED), ListingStatus.ACTIVE);
    }

    @Transactional
    public MyListingResponse withdraw(long owner, long id) {
        return move(owner, id, CHANGEABLE, ListingStatus.WITHDRAWN);
    }

    /** Not a transaction, because making the smaller pictures takes a while. */
    public PhotoResponse addPhoto(long owner, long id, byte[] bytes) {
        ListingStatus status = find(owner, id).getStatus();
        if (status == ListingStatus.TRADED || status == ListingStatus.WITHDRAWN) {
            throw changed(status);
        }
        return PhotoResponse.of(photos.add(id, bytes));
    }

    private MyListingResponse move(long owner, long id, Set<ListingStatus> from, ListingStatus to) {
        Listing listing = locked(owner, id, from);
        listing.setStatus(to);
        return MyListingResponse.of(listing, listing.getVersion());
    }

    private Listing find(long owner, long id) {
        return listings.findByIdAndOwnerId(id, owner).orElseThrow(MyListingService::notFound);
    }

    private Listing locked(long owner, long id, Set<ListingStatus> allowed) {
        Listing listing = listings.lock(id, owner).orElseThrow(MyListingService::notFound);
        if (!allowed.contains(listing.getStatus())) {
            throw changed(listing.getStatus());
        }
        return listing;
    }

    private ListingDraft draft(long id) {
        return drafts.findById(id).orElseThrow();
    }

    private MyListingResponse response(Listing listing) {
        return listing.getStatus() == ListingStatus.DRAFT ? MyListingResponse.of(listing, draft(listing.getId()))
                : MyListingResponse.of(listing, listing.getVersion());
    }

    private MyListingResponse fill(Listing listing, ListingDraft draft, ChangeDraftRequest change) {
        ListingContent content = change.over(draft.content());
        draft.fill(content, checkedCategory(listing.getId(), content));
        drafts.flush();
        return MyListingResponse.of(listing, draft);
    }

    private ListingVersion saveVersion(Listing listing, int number, ListingContent content) {
        Category category = checkedCategory(listing.getId(), content);
        return versions.saveAndFlush(new ListingVersion(listing.getId(), number, content, category));
    }

    private Map<ListingStatus, Long> countByStatus(long owner) {
        Map<ListingStatus, Long> counts = new EnumMap<>(ListingStatus.class);
        for (ListingStatus status : ListingStatus.values()) {
            counts.put(status, 0L);
        }
        for (StatusCount count : listings.countByStatus(owner)) {
            counts.put(count.status(), count.listings());
        }
        return counts;
    }

    /** Refuses what can never be right, also in a draft. Returns the category, null if there is none yet. */
    private Category checkedCategory(long id, ListingContent content) {
        List<FieldProblem> problems = new ArrayList<>();
        Category category = content.category() == null ? null : categories.findPreciseBySlug(content.category()).orElse(null);
        if (content.category() != null && category == null) {
            problems.add(new FieldProblem("category", "Izaberi najprecizniju kategoriju iz spiska"));
        }
        if (content.valueMinor() != null && content.valueMinor() % 100 != 0) {
            problems.add(new FieldProblem("valueMinor", "Unesi ceo broj dinara"));
        }
        if (new HashSet<>(content.photos()).size() < content.photos().size()) {
            problems.add(new FieldProblem("photos", "Ista slika je dodata dva puta"));
        } else if (!photos.belongTo(id, content.photos())) {
            problems.add(new FieldProblem("photos", "Slika više ne postoji, dodaj je ponovo"));
        }
        refuse(problems);
        return category;
    }

    private static List<FieldProblem> missing(ListingContent content) {
        List<FieldProblem> missing = new ArrayList<>();
        if (content.photos().isEmpty()) {
            missing.add(new FieldProblem("photos", "Dodaj bar jednu sliku"));
        }
        if (content.title().isBlank()) {
            missing.add(new FieldProblem("title", "Unesi naslov"));
        }
        if (content.category() == null) {
            missing.add(new FieldProblem("category", "Izaberi kategoriju"));
        }
        if (content.description().isBlank()) {
            missing.add(new FieldProblem("description", "Unesi opis"));
        }
        if (content.condition() == null) {
            missing.add(new FieldProblem("condition", "Izaberi stanje"));
        }
        if (content.valueMinor() == null) {
            missing.add(new FieldProblem("valueMinor", "Unesi vrednost"));
        }
        return missing;
    }

    private static void refuse(List<FieldProblem> problems) {
        if (!problems.isEmpty()) {
            throw new ValidationException(problems);
        }
    }

    private static ApiException notFound() {
        return new NotFoundException("Taj oglas ne postoji");
    }

    private static ApiException changed(ListingStatus status) {
        return new ConflictException("LISTING_CHANGED", "Oglas se u međuvremenu promenio, osveži stranu")
                .with("listingStatus", status);
    }
}
