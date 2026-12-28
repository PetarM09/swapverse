-- The matching engine knows more about a listing than V001 did, and names one condition differently.

-- If both sides can use a courier, distance does not matter.
ALTER TABLE listing_version ADD COLUMN courier boolean NOT NULL DEFAULT false;

ALTER TABLE listing_version DROP CONSTRAINT listing_version_condition_code_check;
UPDATE listing_version SET condition_code = 'USED' WHERE condition_code = 'FAIR';
ALTER TABLE listing_version ADD CONSTRAINT listing_version_condition_code_check
 CHECK(condition_code IN ('NEW','LIKE_NEW','GOOD','USED','DAMAGED'));

-- One lowest condition for the listing instead of one per wanted category. Where they differed the
-- strictest one is kept, so nobody is offered worse than they asked for.
ALTER TABLE preference_set ADD COLUMN min_condition text;
UPDATE preference_set s SET min_condition = coalesce(
 (SELECT CASE r.min_condition WHEN 'FAIR' THEN 'USED' ELSE r.min_condition END
  FROM preference_rule r
  WHERE r.listing_id = s.listing_id AND r.preference_version = s.version_no
  ORDER BY array_position(ARRAY['NEW','LIKE_NEW','GOOD','FAIR','DAMAGED'], r.min_condition)
  LIMIT 1), 'DAMAGED');
ALTER TABLE preference_set ALTER COLUMN min_condition SET NOT NULL;
ALTER TABLE preference_set ADD CONSTRAINT preference_set_min_condition_check
 CHECK(min_condition IN ('NEW','LIKE_NEW','GOOD','USED','DAMAGED'));
ALTER TABLE preference_rule DROP COLUMN min_condition;

-- Is an item from a sibling category fine too.
ALTER TABLE preference_set ADD COLUMN accept_related boolean NOT NULL DEFAULT false;

-- Listings the owner marked as wanted; part of the versioned preferences.
CREATE TABLE preference_favourite (
 listing_id bigint NOT NULL, preference_version integer NOT NULL, favourite_listing_id bigint NOT NULL REFERENCES listing(id),
 PRIMARY KEY(listing_id,preference_version,favourite_listing_id),
 FOREIGN KEY(listing_id,preference_version) REFERENCES preference_set(listing_id,version_no),
 CHECK(favourite_listing_id <> listing_id)
);

-- What was offered for a listing and turned down. It counts only while declined_version is the latest
-- version of the declined listing: once that listing changes, it may be offered again.
CREATE TABLE declined_offer (
 listing_id bigint NOT NULL REFERENCES listing(id), declined_listing_id bigint NOT NULL, declined_version integer NOT NULL,
 declined_at timestamptz NOT NULL DEFAULT now(),
 PRIMARY KEY(listing_id,declined_listing_id,declined_version),
 FOREIGN KEY(declined_listing_id,declined_version) REFERENCES listing_version(listing_id,version_no),
 CHECK(declined_listing_id <> listing_id)
);

-- Notifications belong to the notification service and its own database.
DROP TABLE notification;
