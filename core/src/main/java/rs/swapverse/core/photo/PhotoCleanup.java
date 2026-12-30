package rs.swapverse.core.photo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Deletes photos that were uploaded more than a day ago and are on no draft and no version. */
@Component
public class PhotoCleanup {
    private static final Logger LOG = LoggerFactory.getLogger(PhotoCleanup.class);

    private final PhotoService photos;

    PhotoCleanup(PhotoService photos) {
        this.photos = photos;
    }

    @Scheduled(initialDelayString = "PT5M", fixedDelayString = "PT1H")
    public void run() {
        for (long listingId : photos.listingsWithOldUnused()) {
            try {
                photos.deleteOldUnused(listingId);
            } catch (RuntimeException e) {
                LOG.warn("Unused photos of listing {} stay until the next time", listingId, e);
            }
        }
    }
}
