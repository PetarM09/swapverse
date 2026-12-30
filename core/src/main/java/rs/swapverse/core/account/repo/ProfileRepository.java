package rs.swapverse.core.account.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import rs.swapverse.core.account.domain.Profile;

@Repository
public interface ProfileRepository extends JpaRepository<Profile, Long> {}
