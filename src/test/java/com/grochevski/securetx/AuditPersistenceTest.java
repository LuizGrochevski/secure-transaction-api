package com.grochevski.securetx;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grochevski.securetx.domain.Transfer;
import com.grochevski.securetx.dto.AuthDtos.RegisterRequest;
import com.grochevski.securetx.dto.MfaDtos.MfaEnableRequest;
import com.grochevski.securetx.dto.TransferDtos.ConfirmMfaRequest;
import com.grochevski.securetx.dto.TransferDtos.TransferRequest;
import com.grochevski.securetx.repository.AccountRepository;
import com.grochevski.securetx.repository.AuditLogRepository;
import com.grochevski.securetx.repository.TransferRepository;
import com.grochevski.securetx.repository.UserRepository;
import dev.samstevens.totp.code.DefaultCodeGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sem @Transactional de propósito: cada requisição confirma ou reverte a própria transação,
 * como em produção. Assim o teste prova que a auditoria das falhas fica gravada.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuditPersistenceTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository userRepo;
    @Autowired AccountRepository accountRepo;
    @Autowired AuditLogRepository auditRepo;
    @Autowired TransferRepository transferRepo;

    private String token;
    private Long userId;
    private String pixKeyDestino;

    @BeforeEach
    void setUp() throws Exception {
        String email = "auditoria-" + UUID.randomUUID() + "@test.com";
        token = register(email);
        userId = userRepo.findByEmail(email).orElseThrow().getId();

        String destino = "auditoria-destino-" + UUID.randomUUID() + "@test.com";
        register(destino);
        Long destinoId = userRepo.findByEmail(destino).orElseThrow().getId();
        pixKeyDestino = accountRepo.findByUserId(destinoId).orElseThrow().getPixKey();
    }

    @Test
    void blockedTransferWithoutMfaIsAudited() throws Exception {
        postJson("/transfers", new TransferRequest(pixKeyDestino, new BigDecimal("600.00")))
                .andExpect(status().isConflict());

        assertAudited("TRANSFER_BLOCKED_NO_MFA");
    }

    @Test
    void wrongCodeOnEnableIsAudited() throws Exception {
        String secret = json(postJson("/mfa/setup", null)).get("secret").asText();

        postJson("/mfa/enable", new MfaEnableRequest(wrongCode(secret)))
                .andExpect(status().isBadRequest());

        assertAudited("MFA_ENABLE_FAILED");
    }

    @Test
    void wrongCodeOnConfirmationIsAudited() throws Exception {
        String secret = json(postJson("/mfa/setup", null)).get("secret").asText();
        postJson("/mfa/enable", new MfaEnableRequest(totp(secret))).andExpect(status().isOk());
        String challengeId = json(postJson("/transfers",
                new TransferRequest(pixKeyDestino, new BigDecimal("600.00")))
                .andExpect(status().isAccepted())).get("challengeId").asText();

        postJson("/transfers/confirm-mfa", new ConfirmMfaRequest(challengeId, wrongCode(secret)))
                .andExpect(status().isBadRequest());

        assertAudited("MFA_FAILED");
    }

    @Test
    void confirmationWithoutBalanceMarksTransferAsFailedAndAudits() throws Exception {
        String secret = json(postJson("/mfa/setup", null)).get("secret").asText();
        postJson("/mfa/enable", new MfaEnableRequest(totp(secret))).andExpect(status().isOk());
        JsonNode pending = json(postJson("/transfers",
                new TransferRequest(pixKeyDestino, new BigDecimal("600.00")))
                .andExpect(status().isAccepted()));
        // Gasta parte do saldo entre o pedido e a confirmação
        postJson("/transfers", new TransferRequest(pixKeyDestino, new BigDecimal("450.00")))
                .andExpect(status().isOk());
        ConfirmMfaRequest confirm =
                new ConfirmMfaRequest(pending.get("challengeId").asText(), totp(secret));

        postJson("/transfers/confirm-mfa", confirm)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Saldo insuficiente"));

        Transfer transfer = transferRepo.findById(pending.get("id").asLong()).orElseThrow();
        assertEquals(Transfer.TransferStatus.FAILED, transfer.getStatus());
        assertNull(transfer.getChallengeId());
        assertEquals(0, new BigDecimal("550.00")
                .compareTo(accountRepo.findByUserId(userId).orElseThrow().getBalance()));
        assertAudited("TRANSFER_FAILED");
        // O desafio foi encerrado: não pode ser reutilizado
        postJson("/transfers/confirm-mfa", confirm).andExpect(status().isNotFound());
    }

    private void assertAudited(String action) {
        assertTrue(auditRepo.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .anyMatch(l -> action.equals(l.getAction())), "faltou o registro " + action);
    }

    private String register(String mail) throws Exception {
        String body = mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new RegisterRequest(mail, "SenhaForte123!"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("accessToken").asText();
    }

    private ResultActions postJson(String url, Object body) throws Exception {
        var req = post(url).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON);
        if (body != null) {
            req = req.content(mapper.writeValueAsString(body));
        }
        return mvc.perform(req);
    }

    private JsonNode json(ResultActions actions) throws Exception {
        return mapper.readTree(actions.andReturn().getResponse().getContentAsString());
    }

    private static String totp(String secret) throws Exception {
        long counter = Instant.now().getEpochSecond() / 30;
        return new DefaultCodeGenerator().generate(secret, counter);
    }

    private static String wrongCode(String secret) throws Exception {
        return totp(secret).equals("000000") ? "111111" : "000000";
    }
}
