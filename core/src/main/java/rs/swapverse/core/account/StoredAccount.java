package rs.swapverse.core.account;

/** What signing in needs to know about an account. */
record StoredAccount(long id, String firstName, String lastName, String role, String passwordHash, String status) {
    Account account() {
        return new Account(id, firstName, lastName, role);
    }
}
