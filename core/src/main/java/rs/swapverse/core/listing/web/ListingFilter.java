package rs.swapverse.core.listing.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import rs.swapverse.core.listing.domain.Condition;

/** What a person is looking for, as it stands in the address of the page. */
public record ListingFilter(
        @Size(max = 100, message = "Najviše 100 znakova")
        @Pattern(regexp = "\\P{Cntrl}*", message = "Samo slova i brojevi") String q,
        @Pattern(regexp = "[a-z0-9-]*", message = "Ta kategorija ne postoji") String category,
        Condition minCondition,
        @Min(value = 0, message = "Najmanje 0") Long minValue,
        @Min(value = 0, message = "Najmanje 0") Long maxValue,
        Integer near,
        @Min(value = 1, message = "Od 1 do 500 km") @Max(value = 500, message = "Od 1 do 500 km") Integer maxKm,
        Boolean courier,
        @Min(value = 1, message = "Od 1 do 365 dana") @Max(value = 365, message = "Od 1 do 365 dana") Integer postedWithin,
        Long offer,
        Boolean accepting,
        ListingSort sort,
        @Min(value = 0, message = "Najmanje 0") Integer page,
        @Min(value = 1, message = "Od 1 do 50") @Max(value = 50, message = "Od 1 do 50") Integer size) {
    public ListingFilter {
        q = q == null ? "" : q.strip();
        courier = courier != null && courier;
        accepting = accepting != null && accepting;
        sort = sort == null ? ListingSort.NEWEST : sort;
        page = page == null ? 0 : page;
        size = size == null ? 20 : size;
    }
}
