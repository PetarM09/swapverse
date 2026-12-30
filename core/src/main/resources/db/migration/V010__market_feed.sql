-- Numbers what core tells the matching service about listings: of two messages about the same listing the
-- one with the higher number is newer. The number is taken before the listing is read.
CREATE SEQUENCE market_revision;

-- A listing is read when its event is sent, so the event itself holds only which one it was.
ALTER TABLE outbox_event ALTER COLUMN payload SET DEFAULT '{}';
CREATE INDEX ix_outbox_published ON outbox_event(published_at) WHERE published_at IS NOT NULL;
