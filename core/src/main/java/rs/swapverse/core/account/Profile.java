package rs.swapverse.core.account;

import java.time.Instant;
import rs.swapverse.core.place.Place;

/** A person as they see themselves; place and distance are null until chosen. */
public record Profile(long id, String firstName, String lastName, String role, String email, String about,
                      Place place, Integer maxDistanceKm, Instant joinedAt) {}
