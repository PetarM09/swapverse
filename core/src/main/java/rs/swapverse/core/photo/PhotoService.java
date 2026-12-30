package rs.swapverse.core.photo;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import rs.swapverse.core.common.exception.ConflictException;
import rs.swapverse.core.common.exception.NotFoundException;
import rs.swapverse.core.listing.repo.ListingRepository;
import rs.swapverse.core.photo.domain.Photo;
import rs.swapverse.core.photo.repo.PhotoRepository;
import rs.swapverse.core.photo.storage.PhotoFiles;
import rs.swapverse.core.photo.storage.PhotoReader;

/** Whoever changes photos of a listing first locks that listing, so a photo is not put on it and deleted at once. */
@Service
@RequiredArgsConstructor
public class PhotoService {
    /** Uploaded, but not on the listing: enough to change all eight and try again. */
    private static final int MAX_UNUSED = 16;
    private static final Duration UNUSED_FOR = Duration.ofDays(1);

    private final PhotoRepository photos;
    private final ListingRepository listings;
    private final PhotoFiles files;
    private final TransactionTemplate transaction;

    /** Not a transaction as a whole: the picture is made without holding the database. */
    public UUID add(long listingId, byte[] bytes) {
        refuseTooMany(listingId);
        UUID id = UUID.randomUUID();
        files.save(id, PhotoReader.read(bytes));
        try {
            transaction.executeWithoutResult(status -> {
                listings.lock(listingId).orElseThrow(() -> new NotFoundException("Taj oglas ne postoji"));
                refuseTooMany(listingId);
                photos.save(new Photo(id, listingId));
            });
        } catch (RuntimeException e) {
            files.delete(id);
            throw e;
        }
        return id;
    }

    @Transactional(readOnly = true)
    public boolean belongTo(long listingId, List<UUID> ids) {
        Set<UUID> uploaded = photos.findAllByListingId(listingId).stream().map(Photo::getId).collect(Collectors.toSet());
        return uploaded.containsAll(ids);
    }

    /** Part of deleting a listing. The files go only once that is certain. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void deleteAll(long listingId) {
        delete(photos.findAllByListingId(listingId));
    }

    @Transactional
    public void deleteOldUnused(long listingId) {
        listings.lock(listingId);
        delete(photos.findUnused(listingId, Instant.now().minus(UNUSED_FOR)));
    }

    @Transactional(readOnly = true)
    public List<Long> listingsWithOldUnused() {
        return photos.findListingsWithUnused(Instant.now().minus(UNUSED_FOR));
    }

    private void refuseTooMany(long listingId) {
        if (photos.countUnused(listingId) >= MAX_UNUSED) {
            throw new ConflictException("TOO_MANY_PHOTOS", "Previše slika je poslato, sačuvaj oglas pa nastavi");
        }
    }

    private void delete(List<Photo> unwanted) {
        List<UUID> ids = unwanted.stream().map(Photo::getId).toList();
        photos.deleteAllInBatch(unwanted);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                ids.forEach(files::delete);
            }
        });
    }
}
