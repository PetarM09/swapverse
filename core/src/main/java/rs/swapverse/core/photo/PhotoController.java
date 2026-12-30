package rs.swapverse.core.photo;

import java.time.Duration;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.core.web.ApiException;

@RestController
class PhotoController {
    private final PhotoFiles files;

    PhotoController(PhotoFiles files) {
        this.files = files;
    }

    /** Private, because the first answer to a browser also carries its CSRF cookie. */
    @GetMapping("/api/photos/{id}")
    ResponseEntity<Resource> get(@PathVariable UUID id, @RequestParam(defaultValue = "LARGE") PhotoSize size) {
        Resource picture = files.find(id, size)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Ta slika ne postoji"));
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable()).body(picture);
    }
}
