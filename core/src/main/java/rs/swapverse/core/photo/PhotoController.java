package rs.swapverse.core.photo;

import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.core.common.exception.NotFoundException;
import rs.swapverse.core.photo.domain.PhotoSize;
import rs.swapverse.core.photo.storage.PhotoFiles;

@RestController
@RequiredArgsConstructor
public class PhotoController {
    private final PhotoFiles files;

    /** Private, because the first answer to a browser also carries its CSRF cookie. */
    @GetMapping("/api/photos/{id}")
    public ResponseEntity<Resource> get(@PathVariable UUID id, @RequestParam(defaultValue = "LARGE") PhotoSize size) {
        Resource picture = files.find(id, size)
                .orElseThrow(() -> new NotFoundException("Ta slika ne postoji"));
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable()).body(picture);
    }
}
