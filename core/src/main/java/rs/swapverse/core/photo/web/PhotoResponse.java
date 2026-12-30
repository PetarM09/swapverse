package rs.swapverse.core.photo.web;

import java.util.List;
import java.util.UUID;
import rs.swapverse.core.photo.domain.PhotoSize;

public record PhotoResponse(UUID id, String url, String smallUrl) {
    public static PhotoResponse of(UUID id) {
        String url = "/api/photos/" + id;
        return new PhotoResponse(id, url, url + "?size=" + PhotoSize.SMALL);
    }

    public static List<PhotoResponse> of(List<UUID> ids) {
        return ids.stream().map(PhotoResponse::of).toList();
    }
}
