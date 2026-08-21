package com.grochevski.securetx.repository;

import com.grochevski.securetx.domain.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByUserId(Long userId);
    Optional<Account> findByPixKey(String pixKey);
}
