package rs.swapverse.core.account;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import rs.swapverse.core.place.Place;

@Repository
class AccountRepository {
    private final JdbcClient db;

    AccountRepository(JdbcClient db) {
        this.db = db;
    }

    /** Fails with DuplicateKeyException if the address already has an account. */
    Account create(SignUpRequest person, String email, String passwordHash) {
        Account account = db.sql("""
                INSERT INTO app_user(first_name, last_name, email, password_hash, terms_accepted_at)
                VALUES (?, ?, ?, ?, now()) RETURNING id, first_name, last_name, role""")
                .params(person.firstName(), person.lastName(), email, passwordHash).query(Account.class).single();
        db.sql("INSERT INTO user_profile(user_id) VALUES (?)").param(account.id()).update();
        return account;
    }

    Optional<StoredAccount> byEmail(String email) {
        return db.sql("""
                SELECT id, first_name, last_name, role, password_hash, status FROM app_user
                WHERE lower(email) = lower(?)""").param(email).query(StoredAccount.class).optional();
    }

    Profile profile(long id) {
        return db.sql("""
                SELECT u.id, u.first_name, u.last_name, u.role, u.email, coalesce(p.bio, '') AS about, u.created_at,
                       p.max_distance_km, p.place_id, l.name AS place_name, l.city AS place_city
                FROM app_user u LEFT JOIN user_profile p ON p.user_id = u.id LEFT JOIN place l ON l.id = p.place_id
                WHERE u.id = ?""").param(id).query((row, n) -> {
                    Integer placeId = row.getObject("place_id", Integer.class);
                    Place place = placeId == null ? null
                            : new Place(placeId, row.getString("place_name"), row.getString("place_city"));
                    return new Profile(row.getLong("id"), row.getString("first_name"), row.getString("last_name"),
                            row.getString("role"), row.getString("email"), row.getString("about"), place,
                            row.getObject("max_distance_km", Integer.class),
                            row.getObject("created_at", OffsetDateTime.class).toInstant());
                }).single();
    }

    void change(long id, ProfileChange change) {
        db.sql("UPDATE app_user SET first_name = coalesce(?, first_name), last_name = coalesce(?, last_name) WHERE id = ?")
                .params(change.firstName(), change.lastName(), id).update();
        db.sql("""
                INSERT INTO user_profile(user_id, bio, place_id, max_distance_km) VALUES (:id, :about, :place, :km)
                ON CONFLICT (user_id) DO UPDATE SET bio = coalesce(:about, user_profile.bio),
                 place_id = coalesce(:place, user_profile.place_id),
                 max_distance_km = coalesce(:km, user_profile.max_distance_km)""")
                .param("id", id).param("about", change.about(), Types.VARCHAR)
                .param("place", change.placeId(), Types.INTEGER)
                .param("km", change.maxDistanceKm(), Types.SMALLINT).update();
    }
}
