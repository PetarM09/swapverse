package rs.swapverse.core.photo;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import rs.swapverse.core.web.ApiException;

@Service
public class PhotoService {
    /** Uploaded, but not on the listing: enough to change all eight and try again. */
    private static final int MAX_UNUSED = 16;

    private final PhotoRepository photos;
    private final PhotoFiles files;
    private final TransactionTemplate transaction;

    PhotoService(PhotoRepository photos, PhotoFiles files, TransactionTemplate transaction) {
        this.photos = photos;
        this.files = files;
        this.transaction = transaction;
    }

    /** Not a transaction as a whole: the picture is made without holding the database. */
    public Photo add(long listingId, byte[] bytes) {
        refuseTooMany(listingId);
        UUID id = UUID.randomUUID();
        files.save(id, PhotoReader.read(bytes));
        try {
            transaction.executeWithoutResult(status -> {
                if (!photos.lockListing(listingId)) {
                    throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Taj oglas ne postoji");
                }
                refuseTooMany(listingId);
                photos.add(id, listingId);
            });
        } catch (RuntimeException e) {
            files.delete(id);
            throw e;
        }
        return Photo.of(id);
    }

    public boolean belongTo(long listingId, List<UUID> ids) {
        return new HashSet<>(photos.ofListing(listingId)).containsAll(ids);
    }

    /** Part of deleting a listing. The files go only once that is certain. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void deleteAll(long listingId) {
        deleteFilesAfterCommit(photos.deleteAll(listingId));
    }

    @Transactional
    public void deleteOldUnused(long listingId) {
        photos.lockListing(listingId);
        deleteFilesAfterCommit(photos.deleteOldUnused(listingId));
    }

    List<Long> listingsWithOldUnused() {
        return photos.listingsWithOldUnused();
    }

    private void refuseTooMany(long listingId) {
        if (photos.countUnused(listingId) >= MAX_UNUSED) {
            throw new ApiException(HttpStatus.CONFLICT, "TOO_MANY_PHOTOS", "Previše slika je poslato, sačuvaj oglas pa nastavi");
        }
    }

    private void deleteFilesAfterCommit(List<UUID> ids) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                ids.forEach(files::delete);
            }
        });
    }
}
