package rs.swapverse.core.listing.web;

import rs.swapverse.core.account.domain.Account;

/** What everybody sees about the owner. */
public record OwnerResponse(long id, String firstName, String lastName) {
    public static OwnerResponse of(Account account) {
        return new OwnerResponse(account.getId(), account.getFirstName(), account.getLastName());
    }
}
