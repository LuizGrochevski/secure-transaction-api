package com.grochevski.securetx;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grochevski.securetx.dto.AuthDtos.RegisterRequest;
import com.grochevski.securetx.dto.MfaDtos.MfaEnableRequest;
import com.grochevski.securetx.dto.TransferDtos.ConfirmMfaRequest;
import com.grochevski.securetx.dto.TransferDtos.TransferRequest;
import com.grochevski.securetx.repository.AccountRepository;
import com.grochevski.securetx.repository.AuditLogRepository;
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
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MfaIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository userRepo;
    @Autowired AccountRepository accountRepo;
    @Autowired AuditLogRepository auditRepo;

    private String email;
    private String token;
    private String pixKeyDestino;

    @BeforeEach
    void setUp() throws Exception {
        email = "mfa-" + UUID.randomUUID() + "@test.com";
        token = register(email);
        String destino = "destino-" + UUID.randomUUID() + "@test.com";
        register(destino);
        Long destinoId = userRepo.findByEmail(destino).orElseThrow().getId();
        pixKeyDestino = accountRepo.findByUserId(destinoId).orElseThrow().getPixKey();
    }

    @Test
    void setupAndEnableWithValidCodeActivatesMfaAndAllowsLargeTransfer() throws Exception {
        JsonNode setup = json(postJson("/mfa/setup", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.secret").isNotEmpty())
                .andExpect(jsonPath("$.otpauthUri").value(org.hamcrest.Matchers.startsWith("otpauth://totp/"))));
        String secret = setup.get("secret").asText();
        assertFalse(userRepo.findByEmail(email).orElseThrow().isMfaEnabled());

        postJson("/mfa/enable", new MfaEnableRequest(totp(secret)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mfaEnabled").value(true));
        assertTrue(userRepo.findByEmail(email).orElseThrow().isMfaEnabled());

        // Fluxo completo: transferência alta -> 202 -> confirmação com TOTP -> COMPLETED
        String challengeId = json(postJson("/transfers", new TransferRequest(pixKeyDestino, new BigDecimal("600.00")))
                .andExpect(status().isAccepted())).get("challengeId").asText();
        postJson("/transfers/confirm-mfa", new ConfirmMfaRequest(challengeId, totp(secret)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void enableWithWrongCodeReturns400AndIsAudited() throws Exception {
        String secret = json(postJson("/mfa/setup", null)).get("secret").asText();
        String wrong = totp(secret).equals("000000") ? "111111" : "000000";

        postJson("/mfa/enable", new MfaEnableRequest(wrong))
                .andExpect(status().isBadRequest());

        Long userId = userRepo.findByEmail(email).orElseThrow().getId();
        assertFalse(userRepo.findById(userId).orElseThrow().isMfaEnabled());
        assertTrue(auditRepo.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .anyMatch(l -> "MFA_ENABLE_FAILED".equals(l.getAction())));
    }

    @Test
    void largeTransferWithoutMfaEnabledReturns409() throws Exception {
        postJson("/transfers", new TransferRequest(pixKeyDestino, new BigDecimal("500.00")))
                .andExpect(status().isConflict());
    }

    @Test
    void setupWhenMfaAlreadyEnabledReturns409() throws Exception {
        String secret = json(postJson("/mfa/setup", null)).get("secret").asText();
        postJson("/mfa/enable", new MfaEnableRequest(totp(secret))).andExpect(status().isOk());

        postJson("/mfa/setup", null).andExpect(status().isConflict());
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
}
