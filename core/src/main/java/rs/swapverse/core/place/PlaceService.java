package rs.swapverse.core.place;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.swapverse.core.common.domain.SearchText;
import rs.swapverse.core.common.web.PageResponse;
import rs.swapverse.core.place.repo.PlaceRepository;
import rs.swapverse.core.place.web.PlaceResponse;

@Service
@RequiredArgsConstructor
public class PlaceService {
    private final PlaceRepository places;

    @Transactional(readOnly = true)
    public PageResponse<PlaceResponse> find(String query, int page, int size) {
        String[] words = SearchText.words(query).stream().map(word -> "%" + word + "%").toArray(String[]::new);
        return PageResponse.of(places.search(words, SearchText.literal(query.strip()), PageRequest.of(page, size)),
                PlaceResponse::of);
    }
}
