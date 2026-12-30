package rs.swapverse.core.auth.security;

import rs.swapverse.core.account.domain.Role;

/** Who sent the request. Controllers get it with @AuthenticationPrincipal. */
public record SignedIn(long accountId, Role role) {}
