package rs.swapverse.core.place.web;

import rs.swapverse.core.place.domain.Place;

/** Never the coordinates. */
public record PlaceResponse(int id, String name, String city) {
    public static PlaceResponse of(Place place) {
        return new PlaceResponse(place.getId(), place.getName(), place.getCity());
    }
}
