package rs.swapverse.core.photo;

import java.util.UUID;

public record Photo(UUID id, String url, String smallUrl) {
    public static Photo of(UUID id) {
        String url = "/api/photos/" + id;
        return new Photo(id, url, url + "?size=" + PhotoSize.SMALL);
    }
}
