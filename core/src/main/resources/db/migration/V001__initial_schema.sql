-- SWAPVERSE v0.1: PostgreSQL; execute on an empty database.
-- Monetary values are integer minor units of RSD (para). No real payment processing.
BEGIN;
CREATE TABLE app_user (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 email text NOT NULL CHECK (btrim(email) <> ''), password_hash text NOT NULL,
 display_name text NOT NULL, role text NOT NULL DEFAULT 'USER' CHECK(role IN ('USER','ADMIN')),
 status text NOT NULL DEFAULT 'ACTIVE' CHECK(status IN ('ACTIVE','SUSPENDED','DEACTIVATED')),
 created_at timestamptz NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX uq_user_email ON app_user(lower(email));
CREATE TABLE user_profile (
 user_id bigint PRIMARY KEY REFERENCES app_user(id), city text,
 latitude numeric(9,6) CHECK(latitude BETWEEN -90 AND 90), longitude numeric(9,6) CHECK(longitude BETWEEN -180 AND 180),
 bio text, CHECK((latitude IS NULL) = (longitude IS NULL))
);
CREATE TABLE category (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, parent_id bigint REFERENCES category(id),
 name text NOT NULL, slug text NOT NULL UNIQUE, CHECK(parent_id IS DISTINCT FROM id)
);
CREATE TABLE listing (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, owner_id bigint NOT NULL REFERENCES app_user(id),
 status text NOT NULL DEFAULT 'DRAFT' CHECK(status IN ('DRAFT','ACTIVE','RESERVED','TRADED','WITHDRAWN')),
 created_at timestamptz NOT NULL DEFAULT now(), UNIQUE(id,owner_id)
);
-- Append-only content versions. Latest version is MAX(version_no) for a listing.
CREATE TABLE listing_version (
 listing_id bigint NOT NULL REFERENCES listing(id), version_no integer NOT NULL CHECK(version_no > 0),
 category_id bigint NOT NULL REFERENCES category(id), title text NOT NULL, description text NOT NULL,
 condition_code text NOT NULL CHECK(condition_code IN ('NEW','LIKE_NEW','GOOD','FAIR','DAMAGED')),
 estimated_value_minor bigint NOT NULL CHECK(estimated_value_minor >= 0), attributes jsonb NOT NULL DEFAULT '{}',
 created_at timestamptz NOT NULL DEFAULT now(), PRIMARY KEY(listing_id,version_no), CHECK(jsonb_typeof(attributes)='object')
);
CREATE TABLE listing_image (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, listing_id bigint NOT NULL, version_no integer NOT NULL,
 storage_key text NOT NULL, position integer NOT NULL CHECK(position >= 0),
 FOREIGN KEY(listing_id,version_no) REFERENCES listing_version(listing_id,version_no), UNIQUE(listing_id,version_no,position)
);
-- A user may have several listings; each listing has its own preference versions.
CREATE TABLE preference_set (
 listing_id bigint NOT NULL REFERENCES listing(id), version_no integer NOT NULL CHECK(version_no > 0),
 max_pay_minor bigint NOT NULL DEFAULT 0 CHECK(max_pay_minor >= 0),
 min_receive_minor bigint NOT NULL DEFAULT 0 CHECK(min_receive_minor >= 0),
 max_receive_minor bigint CHECK(max_receive_minor IS NULL OR max_receive_minor >= min_receive_minor),
 max_distance_km numeric(9,2) CHECK(max_distance_km >= 0),
 created_at timestamptz NOT NULL DEFAULT now(), PRIMARY KEY(listing_id,version_no)
);
-- OR across rules; AND within each rule. Empty set means no acceptable item, not wildcard.
CREATE TABLE preference_rule (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, listing_id bigint NOT NULL, preference_version integer NOT NULL,
 category_id bigint NOT NULL REFERENCES category(id), required_attributes jsonb NOT NULL DEFAULT '{}',
 min_condition text NOT NULL CHECK(min_condition IN ('NEW','LIKE_NEW','GOOD','FAIR','DAMAGED')),
 priority integer NOT NULL DEFAULT 1 CHECK(priority BETWEEN 1 AND 100),
 FOREIGN KEY(listing_id,preference_version) REFERENCES preference_set(listing_id,version_no),
 CHECK(jsonb_typeof(required_attributes)='object')
);
CREATE TABLE graph_snapshot (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, market_revision bigint NOT NULL UNIQUE CHECK(market_revision >= 0),
 created_at timestamptz NOT NULL DEFAULT now(), scoring_config jsonb NOT NULL DEFAULT '{}'
);
CREATE TABLE graph_vertex (
 snapshot_id bigint NOT NULL REFERENCES graph_snapshot(id), listing_id bigint NOT NULL,
 owner_id bigint NOT NULL, listing_version integer NOT NULL, preference_version integer NOT NULL,
 PRIMARY KEY(snapshot_id,listing_id), UNIQUE(snapshot_id,listing_id,owner_id),
 FOREIGN KEY(listing_id,owner_id) REFERENCES listing(id,owner_id),
 FOREIGN KEY(listing_id,listing_version) REFERENCES listing_version(listing_id,version_no),
 FOREIGN KEY(listing_id,preference_version) REFERENCES preference_set(listing_id,version_no)
);
CREATE TABLE compatibility_edge (
 snapshot_id bigint NOT NULL, from_listing_id bigint NOT NULL, to_listing_id bigint NOT NULL,
 from_owner_id bigint NOT NULL, to_owner_id bigint NOT NULL,
 score numeric(12,6) NOT NULL CHECK(score BETWEEN 0 AND 1), distance_km numeric(9,2) CHECK(distance_km >= 0),
 PRIMARY KEY(snapshot_id,from_listing_id,to_listing_id), CHECK(from_listing_id <> to_listing_id AND from_owner_id <> to_owner_id),
 FOREIGN KEY(snapshot_id,from_listing_id,from_owner_id) REFERENCES graph_vertex(snapshot_id,listing_id,owner_id),
 FOREIGN KEY(snapshot_id,to_listing_id,to_owner_id) REFERENCES graph_vertex(snapshot_id,listing_id,owner_id)
);
CREATE INDEX ix_edge_incoming ON compatibility_edge(snapshot_id,to_listing_id);
CREATE TABLE optimization_run (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, snapshot_id bigint NOT NULL REFERENCES graph_snapshot(id),
 algorithm text NOT NULL, max_cycle_length integer NOT NULL CHECK(max_cycle_length >= 2),
 parameters jsonb NOT NULL DEFAULT '{}', seed bigint, elapsed_ns bigint CHECK(elapsed_ns >= 0),
 objective numeric, optimality_proven boolean NOT NULL DEFAULT false,
 status text NOT NULL CHECK(status IN ('RUNNING','COMPLETED','FAILED','TIMED_OUT')),
 started_at timestamptz NOT NULL DEFAULT now(), finished_at timestamptz,
 UNIQUE(id,snapshot_id)
);
CREATE TABLE candidate_cycle (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, run_id bigint NOT NULL, snapshot_id bigint NOT NULL,
 canonical_key text NOT NULL, weight numeric NOT NULL, selected boolean NOT NULL DEFAULT false,
 FOREIGN KEY(run_id,snapshot_id) REFERENCES optimization_run(id,snapshot_id),
 UNIQUE(run_id,canonical_key), UNIQUE(id,snapshot_id)
);
CREATE TABLE candidate_member (
 cycle_id bigint NOT NULL, snapshot_id bigint NOT NULL, position integer NOT NULL CHECK(position >= 0),
 listing_id bigint NOT NULL, owner_id bigint NOT NULL,
 PRIMARY KEY(cycle_id,position), UNIQUE(cycle_id,listing_id), UNIQUE(cycle_id,owner_id),
 FOREIGN KEY(cycle_id,snapshot_id) REFERENCES candidate_cycle(id,snapshot_id),
 FOREIGN KEY(snapshot_id,listing_id,owner_id) REFERENCES graph_vertex(snapshot_id,listing_id,owner_id)
);
CREATE TABLE exchange (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 status text NOT NULL DEFAULT 'PROPOSED' CHECK(status IN ('PROPOSED','CONFIRMED','IN_PROGRESS','COMPLETED','CANCELLED','EXPIRED')),
 created_at timestamptz NOT NULL DEFAULT now()
);
-- Terms are immutable after publication; changes produce a new version. Current version = MAX(version_no).
CREATE TABLE exchange_version (
 exchange_id bigint NOT NULL REFERENCES exchange(id), version_no integer NOT NULL CHECK(version_no > 0),
 source_cycle_id bigint REFERENCES candidate_cycle(id), created_at timestamptz NOT NULL DEFAULT now(),
 expires_at timestamptz NOT NULL, PRIMARY KEY(exchange_id,version_no), CHECK(expires_at > created_at)
);
CREATE TABLE exchange_participant (
 exchange_id bigint NOT NULL, version_no integer NOT NULL, user_id bigint NOT NULL,
 offered_listing_id bigint NOT NULL, offered_listing_version integer NOT NULL,
 net_cash_minor bigint NOT NULL DEFAULT 0, -- positive = pays; negative = receives
 PRIMARY KEY(exchange_id,version_no,user_id), UNIQUE(exchange_id,version_no,offered_listing_id),
 UNIQUE(exchange_id,version_no,user_id,offered_listing_id),
 FOREIGN KEY(exchange_id,version_no) REFERENCES exchange_version(exchange_id,version_no),
 FOREIGN KEY(offered_listing_id,user_id) REFERENCES listing(id,owner_id),
 FOREIGN KEY(offered_listing_id,offered_listing_version) REFERENCES listing_version(listing_id,version_no)
);
CREATE TABLE exchange_transfer (
 exchange_id bigint NOT NULL, version_no integer NOT NULL, giver_id bigint NOT NULL, receiver_id bigint NOT NULL,
 listing_id bigint NOT NULL, PRIMARY KEY(exchange_id,version_no,giver_id),
 UNIQUE(exchange_id,version_no,receiver_id), CHECK(giver_id <> receiver_id),
 FOREIGN KEY(exchange_id,version_no,giver_id,listing_id) REFERENCES exchange_participant(exchange_id,version_no,user_id,offered_listing_id),
 FOREIGN KEY(exchange_id,version_no,receiver_id) REFERENCES exchange_participant(exchange_id,version_no,user_id)
);
CREATE TABLE exchange_consent (
 exchange_id bigint NOT NULL, version_no integer NOT NULL, user_id bigint NOT NULL,
 decision text NOT NULL CHECK(decision IN ('ACCEPTED','REJECTED','WITHDRAWN')),
 consent_mode text NOT NULL CHECK(consent_mode IN ('EXACT','ENVELOPE')),
 accepted_terms jsonb NOT NULL, decided_at timestamptz NOT NULL DEFAULT now(),
 PRIMARY KEY(exchange_id,version_no,user_id),
 FOREIGN KEY(exchange_id,version_no,user_id) REFERENCES exchange_participant(exchange_id,version_no,user_id),
 CHECK(jsonb_typeof(accepted_terms)='object')
);
CREATE TABLE reservation (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, exchange_id bigint NOT NULL, version_no integer NOT NULL,
 user_id bigint NOT NULL, listing_id bigint NOT NULL,
 status text NOT NULL CHECK(status IN ('ACTIVE','RELEASED','CONSUMED','EXPIRED')),
 expires_at timestamptz NOT NULL, created_at timestamptz NOT NULL DEFAULT now(),
 FOREIGN KEY(exchange_id,version_no,user_id,listing_id) REFERENCES exchange_participant(exchange_id,version_no,user_id,offered_listing_id),
 CHECK(expires_at > created_at)
);
CREATE UNIQUE INDEX uq_active_listing_reservation ON reservation(listing_id) WHERE status='ACTIVE';
CREATE UNIQUE INDEX uq_active_user_reservation ON reservation(user_id) WHERE status='ACTIVE';
CREATE TABLE handover_confirmation (
 exchange_id bigint NOT NULL, version_no integer NOT NULL, user_id bigint NOT NULL,
 confirmed_at timestamptz NOT NULL DEFAULT now(), PRIMARY KEY(exchange_id,version_no,user_id),
 FOREIGN KEY(exchange_id,version_no,user_id) REFERENCES exchange_participant(exchange_id,version_no,user_id)
);
CREATE TABLE review (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, exchange_id bigint NOT NULL, version_no integer NOT NULL,
 reviewer_id bigint NOT NULL, subject_id bigint NOT NULL, rating smallint NOT NULL CHECK(rating BETWEEN 1 AND 5),
 comment text, created_at timestamptz NOT NULL DEFAULT now(), CHECK(reviewer_id <> subject_id),
 UNIQUE(exchange_id,reviewer_id,subject_id),
 FOREIGN KEY(exchange_id,version_no,reviewer_id) REFERENCES exchange_participant(exchange_id,version_no,user_id),
 FOREIGN KEY(exchange_id,version_no,subject_id) REFERENCES exchange_participant(exchange_id,version_no,user_id)
);
CREATE TABLE notification (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, user_id bigint NOT NULL REFERENCES app_user(id),
 kind text NOT NULL, payload jsonb NOT NULL DEFAULT '{}', created_at timestamptz NOT NULL DEFAULT now(), read_at timestamptz
);
CREATE TABLE audit_event (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, actor_id bigint REFERENCES app_user(id),
 action text NOT NULL, aggregate_type text NOT NULL, aggregate_id bigint NOT NULL,
 details jsonb NOT NULL DEFAULT '{}', created_at timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE outbox_event (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, aggregate_type text NOT NULL, aggregate_id bigint NOT NULL,
 event_type text NOT NULL, payload jsonb NOT NULL, created_at timestamptz NOT NULL DEFAULT now(),
 published_at timestamptz, attempts integer NOT NULL DEFAULT 0 CHECK(attempts >= 0)
);
CREATE INDEX ix_outbox_pending ON outbox_event(id) WHERE published_at IS NULL;
CREATE INDEX ix_listing_owner ON listing(owner_id,status);
CREATE INDEX ix_listing_version_category ON listing_version(category_id);
CREATE INDEX ix_notification_user ON notification(user_id,created_at DESC);
CREATE INDEX ix_reservation_expiry ON reservation(expires_at) WHERE status='ACTIVE';
CREATE INDEX ix_participant_user ON exchange_participant(user_id);
COMMIT;
