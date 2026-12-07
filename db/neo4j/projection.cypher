// Optional experimental projection, not source of truth. Use one snapshot at a time.
CREATE CONSTRAINT offer_key IF NOT EXISTS FOR (o:Offer) REQUIRE (o.snapshotId, o.listingId) IS UNIQUE;
// The importer must attach ownerId, listingVersion and preferenceVersion to Offer nodes.
// CAN_GIVE_TO edges must have the same snapshotId as both endpoints; create with MERGE.
// Example query: simple cycles length 2–4; one unique owner per position, canonical rotation.
// Run separately after importing a snapshot; supply $snapshotId.
MATCH p=(a:Offer)-[:CAN_GIVE_TO*2..4]->(a)
WHERE all(n IN nodes(p) WHERE n.snapshotId = $snapshotId)
WITH nodes(p)[0..-1] AS ns, relationships(p) AS rs
WHERE all(n IN ns WHERE single(m IN ns WHERE m.ownerId = n.ownerId))
  AND all(n IN ns WHERE ns[0].listingId <= n.listingId)
RETURN [n IN ns | n.listingId] AS cycle,
       reduce(s=0.0, r IN rs | s + r.score) AS weight;
