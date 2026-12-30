package rs.swapverse.core.security;

/** Who sent the request. Controllers get it with @AuthenticationPrincipal. */
public record SignedIn(long accountId, String role) {}
