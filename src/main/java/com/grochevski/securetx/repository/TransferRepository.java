package com.grochevski.securetx.repository;

import com.grochevski.securetx.domain.Account;
import com.grochevski.securetx.domain.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TransferRepository extends JpaRepository<Transfer, Long> {
    @Query("SELECT t FROM Transfer t WHERE t.fromAccount.user.id = :userId OR t.toAccount.user.id = :userId ORDER BY t.createdAt DESC")
    List<Transfer> findByUserId(Long userId);

    Optional<Transfer> findByChallengeId(String challengeId);

    boolean existsByFromAccountAndToAccountAndAmountAndCreatedAtAfter(
            Account fromAccount, Account toAccount, BigDecimal amount, Instant after);
}
