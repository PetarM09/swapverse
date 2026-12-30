-- What the owner wants now. Changing it for a published listing makes a new version, like the listing itself.
ALTER TABLE listing ADD COLUMN current_preferences integer;

-- A listing published before this gets preferences that match nothing until the owner fills them in.
INSERT INTO preference_set(listing_id, version_no, min_condition, max_distance_km)
 SELECT id, 1, 'GOOD', 5 FROM listing l
 WHERE status <> 'DRAFT' AND NOT EXISTS (SELECT 1 FROM preference_set p WHERE p.listing_id = l.id);
UPDATE listing l SET current_preferences = (SELECT max(version_no) FROM preference_set p WHERE p.listing_id = l.id);

ALTER TABLE listing
 ADD FOREIGN KEY(id,current_preferences) REFERENCES preference_set(listing_id,version_no),
 ADD CHECK(status = 'DRAFT' OR current_preferences IS NOT NULL);

-- The engine needs a limit for everybody.
UPDATE preference_set SET max_distance_km = 20 WHERE max_distance_km IS NULL;
ALTER TABLE preference_set
 ALTER COLUMN max_distance_km TYPE integer USING ceil(max_distance_km),
 ALTER COLUMN max_distance_km SET NOT NULL;

ALTER TABLE preference_rule ADD UNIQUE(listing_id,preference_version,category_id);
CREATE INDEX ix_favourite_wanted ON preference_favourite(favourite_listing_id);
