package com.grochevski.securetx.service;

import com.grochevski.securetx.domain.Account;
import com.grochevski.securetx.dto.AccountDtos.AccountResponse;
import com.grochevski.securetx.exception.NotFoundException;
import com.grochevski.securetx.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepo;

    /** Retorna somente a conta do usuário autenticado (o id vem do JWT, nunca da requisição). */
    @Transactional(readOnly = true)
    public AccountResponse getMyAccount(Long userId) {
        Account account = accountRepo.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Conta não encontrada"));
        return new AccountResponse(
                account.getUser().getEmail(),
                account.getPixKey(),
                account.getBalance(),
                account.getUser().isMfaEnabled());
    }
}
