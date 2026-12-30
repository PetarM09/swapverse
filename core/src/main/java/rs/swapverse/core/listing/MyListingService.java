package rs.swapverse.core.listing;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import rs.swapverse.core.category.CategoryRepository;
import rs.swapverse.core.photo.Photo;
import rs.swapverse.core.photo.PhotoService;
import rs.swapverse.core.web.ApiException;
import rs.swapverse.core.web.FieldProblem;

/** What an owner can do with a listing. Each change first locks the listing and then checks its status. */
@Service
class MyListingService {
    private static final Set<ListingStatus> CHANGEABLE = EnumSet.of(ListingStatus.ACTIVE, ListingStatus.PAUSED);

    private final ListingRepository listings;
    private final CategoryRepository categories;
    private final PhotoService photos;

    MyListingService(ListingRepository listings, CategoryRepository categories, PhotoService photos) {
        this.listings = listings;
        this.categories = categories;
        this.photos = photos;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public MyListingPage list(long owner, Set<ListingStatus> statuses, int page, int size) {
        Set<ListingStatus> wanted = statuses.isEmpty() ? EnumSet.allOf(ListingStatus.class) : statuses;
        Map<ListingStatus, Long> counts = listings.count(owner);
        long total = wanted.stream().mapToLong(counts::get).sum();
        return new MyListingPage(listings.find(owner, wanted, page, size), page, size, total, counts);
    }

    public MyListing get(long owner, long id) {
        return listings.find(owner, id).orElseThrow(MyListingService::notFound);
    }

    public List<ListingVersion> versions(long owner, long id) {
        get(owner, id);
        return listings.versions(id);
    }

    @Transactional
    public MyListing createDraft(long owner, DraftChange change) {
        long id = listings.createDraft(owner);
        saveDraft(id, change.over(Content.EMPTY));
        return get(owner, id);
    }

    @Transactional
    public MyListing changeDraft(long owner, long id, DraftChange change) {
        saveDraft(id, change.over(locked(owner, id, EnumSet.of(ListingStatus.DRAFT)).content()));
        return get(owner, id);
    }

    @Transactional
    public void deleteDraft(long owner, long id) {
        locked(owner, id, EnumSet.of(ListingStatus.DRAFT));
        photos.deleteAll(id);
        listings.delete(id);
    }

    @Transactional
    public MyListing publish(long owner, long id) {
        Content content = locked(owner, id, EnumSet.of(ListingStatus.DRAFT)).content();
        List<FieldProblem> missing = missing(content);
        if (!listings.ownerHasPlace(owner)) {
            missing.add(new FieldProblem("place", "Izaberi svoj deo grada u profilu"));
        }
        refuse(missing);
        listings.addVersion(id, 1, content, checked(id, content));
        listings.publish(id);
        return get(owner, id);
    }

    @Transactional
    public MyListing addVersion(long owner, long id, NewVersion change) {
        MyListing now = locked(owner, id, CHANGEABLE);
        if (!now.version().equals(change.basedOn())) {
            throw changed(now.status());
        }
        Content content = change.content();
        refuse(missing(content));
        long categoryId = checked(id, content);
        if (!content.equals(now.content())) {
            listings.addVersion(id, now.version() + 1, content, categoryId);
        }
        return get(owner, id);
    }

    @Transactional
    public MyListing pause(long owner, long id) {
        return move(owner, id, EnumSet.of(ListingStatus.ACTIVE), ListingStatus.PAUSED);
    }

    @Transactional
    public MyListing resume(long owner, long id) {
        return move(owner, id, EnumSet.of(ListingStatus.PAUSED), ListingStatus.ACTIVE);
    }

    @Transactional
    public MyListing withdraw(long owner, long id) {
        return move(owner, id, CHANGEABLE, ListingStatus.WITHDRAWN);
    }

    /** Not a transaction, because making the smaller pictures takes a while. */
    public Photo addPhoto(long owner, long id, byte[] bytes) {
        ListingStatus status = get(owner, id).status();
        if (status == ListingStatus.TRADED || status == ListingStatus.WITHDRAWN) {
            throw changed(status);
        }
        return photos.add(id, bytes);
    }

    private MyListing move(long owner, long id, Set<ListingStatus> from, ListingStatus to) {
        locked(owner, id, from);
        listings.changeStatus(id, to);
        return get(owner, id);
    }

    private MyListing locked(long owner, long id, Set<ListingStatus> allowed) {
        if (!listings.lock(owner, id)) {
            throw notFound();
        }
        MyListing now = get(owner, id);
        if (!allowed.contains(now.status())) {
            throw changed(now.status());
        }
        return now;
    }

    private void saveDraft(long id, Content content) {
        listings.saveDraft(id, content, checked(id, content));
    }

    /** Refuses what can never be right, also in a draft. Returns the id of the category, null if there is none yet. */
    private Long checked(long id, Content content) {
        List<FieldProblem> problems = new ArrayList<>();
        Long categoryId = content.category() == null ? null : categories.preciseId(content.category()).orElse(null);
        if (content.category() != null && categoryId == null) {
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
        return categoryId;
    }

    private static List<FieldProblem> missing(Content content) {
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
            throw ApiException.invalid(problems);
        }
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Taj oglas ne postoji");
    }

    private static ApiException changed(ListingStatus status) {
        return new ApiException(HttpStatus.CONFLICT, "LISTING_CHANGED", "Oglas se u međuvremenu promenio, osveži stranu")
                .with("listingStatus", status);
    }
}
