package rs.swapverse.core.listing.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import rs.swapverse.core.listing.domain.ListingDraft;

@Repository
public interface ListingDraftRepository extends JpaRepository<ListingDraft, Long> {}
