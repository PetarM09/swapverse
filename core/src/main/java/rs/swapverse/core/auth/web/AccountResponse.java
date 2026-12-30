package rs.swapverse.core.auth.web;

import rs.swapverse.core.account.domain.Account;
import rs.swapverse.core.account.domain.Role;

public record AccountResponse(long id, String firstName, String lastName, Role role) {
    public static AccountResponse of(Account account) {
        return new AccountResponse(account.getId(), account.getFirstName(), account.getLastName(), account.getRole());
    }
}
