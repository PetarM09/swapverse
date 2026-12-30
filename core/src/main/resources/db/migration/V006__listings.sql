-- Listings: drafts that are not complete yet, photos, the current version and what search needs.
CREATE EXTENSION IF NOT EXISTS pg_trgm;

ALTER TABLE category ADD COLUMN position integer NOT NULL DEFAULT 0;

-- The version people see now, and when the listing first came to the market. Both are null for a draft.
ALTER TABLE listing ADD COLUMN current_version integer, ADD COLUMN published_at timestamptz;
UPDATE listing l SET current_version = (SELECT max(version_no) FROM listing_version v WHERE v.listing_id = l.id);
UPDATE listing SET published_at = created_at WHERE status <> 'DRAFT';
ALTER TABLE listing
 ADD FOREIGN KEY(id,current_version) REFERENCES listing_version(listing_id,version_no),
 ADD CHECK(status = 'DRAFT' OR (current_version IS NOT NULL AND published_at IS NOT NULL));
CREATE INDEX ix_listing_newest ON listing(published_at DESC, id DESC) WHERE status = 'ACTIVE';

-- Title, description and names of the categories, in small letters and without accents.
ALTER TABLE listing_version ADD COLUMN search_text text NOT NULL DEFAULT '';
UPDATE listing_version SET search_text = unaccent(lower(title || ' ' || description));
CREATE INDEX ix_version_search ON listing_version USING gin(search_text gin_trgm_ops);

-- What the owner has filled in so far. Publishing turns it into version 1 and deletes it.
CREATE TABLE listing_draft (
 listing_id bigint PRIMARY KEY REFERENCES listing(id) ON DELETE CASCADE,
 title text NOT NULL DEFAULT '', description text NOT NULL DEFAULT '', category_id bigint REFERENCES category(id),
 condition_code text CHECK(condition_code IN ('NEW','LIKE_NEW','GOOD','USED','DAMAGED')),
 estimated_value_minor bigint CHECK(estimated_value_minor >= 0), courier boolean NOT NULL DEFAULT false,
 photo_ids uuid[] NOT NULL DEFAULT '{}', updated_at timestamptz NOT NULL DEFAULT now()
);

-- An uploaded photo. The files are named by its id, which cannot be guessed. Versions share photos.
CREATE TABLE photo (
 id uuid PRIMARY KEY, listing_id bigint NOT NULL REFERENCES listing(id),
 created_at timestamptz NOT NULL DEFAULT now(), UNIQUE(id,listing_id)
);
CREATE INDEX ix_photo_listing ON photo(listing_id);
ALTER TABLE listing_image DROP COLUMN storage_key, ADD COLUMN photo_id uuid NOT NULL,
 ADD FOREIGN KEY(photo_id,listing_id) REFERENCES photo(id,listing_id);
CREATE INDEX ix_listing_image_photo ON listing_image(photo_id);
