package rs.swapverse.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers(disabledWithoutDocker = true)
class MigrationIT {
    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");

    private JdbcClient db;

    @BeforeEach
    void emptyDatabase() {
        db = JdbcClient.create(new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
        db.sql("DROP SCHEMA public CASCADE").update();
        db.sql("CREATE SCHEMA public").update();
    }

    @Test
    void v003KeepsTheStrictestConditionAndRenamesFair() {
        migrateTo("002");
        db.sql("INSERT INTO app_user(email, password_hash, display_name) VALUES ('a@example.com', 'x', 'A')").update();
        db.sql("INSERT INTO category(name, slug) VALUES ('Books', 'books'), ('Games', 'games')").update();
        listing("FAIR");
        listing("GOOD");
        listing("NEW");
        db.sql("INSERT INTO preference_set(listing_id, version_no) VALUES (1, 1), (2, 1), (3, 1)").update();
        db.sql("""
                INSERT INTO preference_rule(listing_id, preference_version, category_id, min_condition)
                VALUES (1, 1, 1, 'DAMAGED'), (1, 1, 2, 'GOOD'), (2, 1, 1, 'FAIR')""").update();

        migrateTo("latest");

        assertThat(db.sql("SELECT condition_code FROM listing_version ORDER BY listing_id")
                .query(String.class).list()).containsExactly("USED", "GOOD", "NEW");
        // listing 1 had two different conditions, listing 3 had none
        assertThat(db.sql("SELECT min_condition FROM preference_set ORDER BY listing_id")
                .query(String.class).list()).containsExactly("GOOD", "USED", "DAMAGED");
    }

    @Test
    void anOfferIsDeclinedOncePerVersionOfAListing() {
        migrateTo("latest");
        db.sql("INSERT INTO app_user(email, password_hash, first_name, last_name) VALUES ('a@example.com', 'x', 'A', 'B')").update();
        db.sql("INSERT INTO category(name, slug) VALUES ('Books', 'books')").update();
        listing("USED");
        listing("NEW");
        String decline = "INSERT INTO declined_offer(listing_id, declined_listing_id, declined_version) VALUES (1, ?, ?)";
        db.sql(decline).params(2, 1).update();

        assertThatThrownBy(() -> db.sql(decline).params(2, 1).update())
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> db.sql(decline).params(2, 2).update())
                .as("version 2 does not exist").isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> db.sql(decline).params(1, 1).update())
                .as("own listing").isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> listing("FAIR")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void v004SplitsTheNameAndKeepsTheProfile() {
        migrateTo("003");
        db.sql("""
                INSERT INTO app_user(email, password_hash, display_name)
                VALUES ('a@example.com', 'x', ' Ana Marija  Kovač '), ('b@example.com', 'x', 'Luka')""").update();
        db.sql("INSERT INTO user_profile(user_id, city, bio) VALUES (1, 'Niš', 'Books')").update();

        migrateTo("latest");

        assertThat(db.sql("SELECT first_name || '|' || last_name FROM app_user ORDER BY id").query(String.class).list())
                .containsExactly("Ana|Marija  Kovač", "Luka|");
        assertThat(db.sql("SELECT bio FROM user_profile").query(String.class).single()).isEqualTo("Books");
        assertThat(db.sql("SELECT count(*) FROM place WHERE city = 'Novi Sad' AND name IN ('Novi Sad', 'Grbavica')")
                .query(Integer.class).single()).isEqualTo(2);
    }

    private void migrateTo(String version) {
        Flyway.configure().dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .target(version).load().migrate();
    }

    private void listing(String condition) {
        long id = db.sql("INSERT INTO listing(owner_id, status) VALUES (1, 'ACTIVE') RETURNING id")
                .query(Long.class).single();
        db.sql("""
                INSERT INTO listing_version(listing_id, version_no, category_id, title, description,
                                            condition_code, estimated_value_minor)
                VALUES (?, 1, 1, 'Title', 'Text', ?, 100000)""").params(id, condition).update();
    }
}
