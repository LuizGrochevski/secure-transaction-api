package com.grochevski.securetx.service;

import com.grochevski.securetx.domain.*;
import com.grochevski.securetx.dto.TransferDtos.*;
import com.grochevski.securetx.exception.ConflictException;
import com.grochevski.securetx.exception.ForbiddenException;
import com.grochevski.securetx.exception.InsufficientBalanceException;
import com.grochevski.securetx.exception.InvalidMfaCodeException;
import com.grochevski.securetx.exception.MfaRequiredException;
import com.grochevski.securetx.exception.NotFoundException;
import com.grochevski.securetx.repository.AccountRepository;
import com.grochevski.securetx.repository.TransferRepository;
import com.grochevski.securetx.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransferService {

    private static final Duration DUPLICATE_WINDOW = Duration.ofSeconds(5);

    private final AccountRepository accountRepo;
    private final TransferRepository transferRepo;
    private final UserRepository userRepo;
    private final AuditService auditService;
    private final MfaService mfaService;

    @Value("${app.mfa.threshold-cents}")
    private long mfaThresholdCents;

    @Transactional(noRollbackFor = MfaRequiredException.class)
    public TransferResponse initiate(Long userId, TransferRequest req, String ip) {
        Account from = accountRepo.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Conta de origem não encontrada"));
        Account to = accountRepo.findByPixKey(req.toPixKey())
                .orElseThrow(() -> new NotFoundException("Chave PIX de destino não encontrada"));

        if (from.getId().equals(to.getId())) {
            throw new IllegalArgumentException("Não é possível transferir para a própria conta");
        }
        if (from.getBalance().compareTo(req.amount()) < 0) {
            throw new IllegalArgumentException("Saldo insuficiente");
        }

        long amountCents = req.amount().multiply(new BigDecimal("100")).longValue();
        boolean needsMfa = amountCents >= mfaThresholdCents;

        if (needsMfa && !from.getUser().isMfaEnabled()) {
            auditService.log(userId, "TRANSFER_BLOCKED_NO_MFA", "transfer", null, ip);
            throw new MfaRequiredException();
        }

        // Dupla submissão: mesma origem, destino e valor em poucos segundos
        if (transferRepo.existsByFromAccountAndToAccountAndAmountAndCreatedAtAfter(
                from, to, req.amount(), Instant.now().minus(DUPLICATE_WINDOW))) {
            throw new ConflictException(
                    "Transferência idêntica enviada há instantes. Confira o extrato antes de repetir");
        }

        if (needsMfa) {
            String challengeId = UUID.randomUUID().toString();
            Transfer transfer = Transfer.builder()
                    .fromAccount(from)
                    .toAccount(to)
                    .amount(req.amount())
                    .status(Transfer.TransferStatus.PENDING_MFA)
                    .challengeId(challengeId)
                    .build();
            transferRepo.save(transfer);
            auditService.log(userId, "TRANSFER_PENDING_MFA", "transfer", challengeId, ip);
            return new TransferResponse(transfer.getId(), "PENDING_MFA", challengeId, req.amount());
        }

        return executeTransfer(from, to, req.amount(), userId, ip);
    }

    @Transactional(noRollbackFor = {InvalidMfaCodeException.class, InsufficientBalanceException.class})
    public TransferResponse confirmMfa(Long userId, ConfirmMfaRequest req, String ip) {
        Transfer transfer = transferRepo.findByChallengeId(req.challengeId())
                .orElseThrow(() -> new NotFoundException("Desafio MFA não encontrado"));

        if (!transfer.getFromAccount().getUser().getId().equals(userId)) {
            throw new ForbiddenException("Esta transferência não pertence ao usuário autenticado"); // IDOR
        }
        if (transfer.getStatus() != Transfer.TransferStatus.PENDING_MFA) {
            throw new ConflictException("Esta transferência não está aguardando confirmação MFA");
        }

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));
        if (!mfaService.verify(user.getMfaSecret(), req.code())) {
            auditService.log(userId, "MFA_FAILED", "transfer", req.challengeId(), ip);
            throw new InvalidMfaCodeException();
        }
        // O saldo pode ter mudado entre o pedido e a confirmação
        if (transfer.getFromAccount().getBalance().compareTo(transfer.getAmount()) < 0) {
            transfer.setStatus(Transfer.TransferStatus.FAILED);
            transfer.setChallengeId(null);
            transferRepo.save(transfer);
            auditService.log(userId, "TRANSFER_FAILED", "transfer",
                    transfer.getId().toString(), ip);
            throw new InsufficientBalanceException();
        }

        return executeTransfer(
                transfer.getFromAccount(),
                transfer.getToAccount(),
                transfer.getAmount(),
                userId, ip, transfer);
    }

    private TransferResponse executeTransfer(Account from, Account to, BigDecimal amount,
                                             Long userId, String ip) {
        return executeTransfer(from, to, amount, userId, ip, null);
    }

    private TransferResponse executeTransfer(Account from, Account to, BigDecimal amount,
                                             Long userId, String ip, Transfer existing) {
        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));
        accountRepo.save(from);
        accountRepo.save(to);

        Transfer transfer = existing != null ? existing : Transfer.builder()
                .fromAccount(from)
                .toAccount(to)
                .amount(amount)
                .build();
        transfer.setStatus(Transfer.TransferStatus.COMPLETED);
        transfer.setChallengeId(null);
        transferRepo.save(transfer);

        auditService.log(userId, "TRANSFER_COMPLETED", "transfer",
                transfer.getId().toString(), ip);
        return new TransferResponse(transfer.getId(), "COMPLETED", null, amount);
    }

    @Transactional(readOnly = true)
    public List<TransferView> listMyTransfers(Long userId) {
        return transferRepo.findByUserId(userId).stream() // ownership enforced in query
                // Quem recebe só vê o que foi de fato creditado
                .filter(t -> t.getStatus() == Transfer.TransferStatus.COMPLETED
                        || t.getFromAccount().getUser().getId().equals(userId))
                .map(t -> toView(t, userId))
                .toList();
    }

    private static TransferView toView(Transfer t, Long userId) {
        boolean sent = t.getFromAccount().getUser().getId().equals(userId);
        Account counterpart = sent ? t.getToAccount() : t.getFromAccount();
        return new TransferView(
                t.getId(),
                sent ? "ENVIADA" : "RECEBIDA",
                counterpart.getPixKey(),
                t.getAmount(),
                t.getStatus().name(),
                t.getCreatedAt());
    }
}
