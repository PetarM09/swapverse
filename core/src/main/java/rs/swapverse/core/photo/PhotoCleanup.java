package rs.swapverse.core.photo;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Deletes photos that were uploaded more than a day ago and are on no draft and no version. */
@Slf4j
@Component
@RequiredArgsConstructor
public class PhotoCleanup {
    private final PhotoService photos;

    @Scheduled(initialDelayString = "PT5M", fixedDelayString = "PT1H")
    public void run() {
        for (long listingId : photos.listingsWithOldUnused()) {
            try {
                photos.deleteOldUnused(listingId);
            } catch (RuntimeException e) {
                log.warn("Unused photos of listing {} stay until the next time", listingId, e);
            }
        }
    }
}
