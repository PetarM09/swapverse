-- Accounts: first and last name, part of town from a list, sessions and wrong sign-ins.
CREATE EXTENSION IF NOT EXISTS unaccent;

ALTER TABLE app_user
 ADD COLUMN first_name text, ADD COLUMN last_name text, ADD COLUMN terms_accepted_at timestamptz;
UPDATE app_user SET first_name = split_part(btrim(display_name), ' ', 1),
 last_name = btrim(substr(btrim(display_name), length(split_part(btrim(display_name), ' ', 1)) + 1));
ALTER TABLE app_user
 ALTER COLUMN first_name SET NOT NULL, ALTER COLUMN last_name SET NOT NULL, DROP COLUMN display_name;

-- A town or a part of it. For the whole town, name is the same as city.
CREATE TABLE place (
 id integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY, city text NOT NULL, name text NOT NULL,
 latitude numeric(9,6) NOT NULL CHECK(latitude BETWEEN -90 AND 90),
 longitude numeric(9,6) NOT NULL CHECK(longitude BETWEEN -180 AND 180), UNIQUE(city, name)
);

-- A person is only as precisely located as the part of town they chose.
ALTER TABLE user_profile
 DROP COLUMN city, DROP COLUMN latitude, DROP COLUMN longitude,
 ADD COLUMN place_id integer REFERENCES place(id),
 ADD COLUMN max_distance_km smallint CHECK(max_distance_km BETWEEN 1 AND 20),
 ADD CHECK(char_length(bio) <= 300);

-- Counted by address, also when there is no such account, so the answer does not tell which ones exist.
CREATE TABLE sign_in_attempt (
 email text PRIMARY KEY, failed integer NOT NULL CHECK(failed > 0), expires_at timestamptz NOT NULL
);

-- Spring Session 4.2, org/springframework/session/jdbc/schema-postgresql.sql. principal_name is app_user.id.
CREATE TABLE spring_session (
 primary_id char(36) PRIMARY KEY, session_id char(36) NOT NULL, creation_time bigint NOT NULL,
 last_access_time bigint NOT NULL, max_inactive_interval int NOT NULL, expiry_time bigint NOT NULL,
 principal_name varchar(100)
);
CREATE UNIQUE INDEX spring_session_ix1 ON spring_session(session_id);
CREATE INDEX spring_session_ix2 ON spring_session(expiry_time);
CREATE INDEX spring_session_ix3 ON spring_session(principal_name);
CREATE TABLE spring_session_attributes (
 session_primary_id char(36) NOT NULL REFERENCES spring_session(primary_id) ON DELETE CASCADE,
 attribute_name varchar(200) NOT NULL, attribute_bytes bytea NOT NULL,
 PRIMARY KEY(session_primary_id, attribute_name)
);
