package rs.swapverse.core.place;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.core.common.web.PageResponse;
import rs.swapverse.core.place.web.PlaceResponse;

@RestController
@RequiredArgsConstructor
public class PlaceController {
    private final PlaceService places;

    @GetMapping("/api/places")
    public PageResponse<PlaceResponse> find(
            @RequestParam(defaultValue = "") @Size(max = 100, message = "Najviše 100 znakova")
            @Pattern(regexp = "\\P{Cntrl}*", message = "Samo slova i brojevi") String q,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Najmanje 0") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Najmanje 1")
            @Max(value = 50, message = "Najviše 50") int size) {
        return places.find(q, page, size);
    }
}
