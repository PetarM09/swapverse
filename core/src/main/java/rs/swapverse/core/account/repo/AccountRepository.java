package rs.swapverse.core.account.repo;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import rs.swapverse.core.account.domain.Account;
import rs.swapverse.core.account.domain.AccountStatus;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {
    /** Lower case on both sides, like the unique index. */
    @Query("SELECT a FROM Account a WHERE lower(a.email) = lower(:email)")
    Optional<Account> findByEmail(String email);

    Optional<Account> findByIdAndStatus(Long id, AccountStatus status);
}
