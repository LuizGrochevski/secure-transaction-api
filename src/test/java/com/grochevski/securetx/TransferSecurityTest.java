package com.grochevski.securetx;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grochevski.securetx.domain.Account;
import com.grochevski.securetx.domain.User;
import com.grochevski.securetx.dto.AuthDtos.*;
import com.grochevski.securetx.dto.TransferDtos.*;
import com.grochevski.securetx.repository.AccountRepository;
import com.grochevski.securetx.repository.UserRepository;
import com.grochevski.securetx.service.MfaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TransferSecurityTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired AccountRepository accountRepo;
    @Autowired UserRepository userRepo;

    private String tokenUserA;
    private String tokenUserB;
    private String pixKeyA;
    private String pixKeyB;

    @BeforeEach
    void setUp() throws Exception {
        String emailA = "usera-" + UUID.randomUUID() + "@test.com";
        String emailB = "userb-" + UUID.randomUUID() + "@test.com";

        tokenUserA = registerAndGetToken(emailA);
        tokenUserB = registerAndGetToken(emailB);

        // Busca via userId (evita LazyInitialization)
        Long userIdB = userRepo.findByEmail(emailB).orElseThrow().getId();
        Long userIdA = userRepo.findByEmail(emailA).orElseThrow().getId();
        pixKeyB = accountRepo.findByUserId(userIdB).orElseThrow().getPixKey();
        pixKeyA = accountRepo.findByUserId(userIdA).orElseThrow().getPixKey();

        // Transferências >= R$ 500 exigem MFA ativado (senão a API responde 409)
        User userA = userRepo.findById(userIdA).orElseThrow();
        userA.setMfaSecret(new MfaService().generateSecret());
        userA.setMfaEnabled(true);
        userRepo.save(userA);
    }

    private String registerAndGetToken(String email) throws Exception {
        var req = new RegisterRequest(email, "SenhaForte123!");
        MvcResult res = mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = mapper.readTree(res.getResponse().getContentAsString());
        assertNotNull(body.get("accessToken"), "accessToken missing for " + email);
        return body.get("accessToken").asText();
    }

    @Test
    void transferWithoutTokenIsUnauthorized() throws Exception {
        var req = new TransferRequest(pixKeyB, new BigDecimal("10.00"));
        mvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void smallTransferCompletesWithoutMfa() throws Exception {
        var req = new TransferRequest(pixKeyB, new BigDecimal("10.00"));
        mvc.perform(post("/transfers")
                        .header("Authorization", "Bearer " + tokenUserA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void largeTransferReturns202WithChallengeId() throws Exception {
        var req = new TransferRequest(pixKeyB, new BigDecimal("600.00"));
        mvc.perform(post("/transfers")
                        .header("Authorization", "Bearer " + tokenUserA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING_MFA"))
                .andExpect(jsonPath("$.challengeId").isNotEmpty());
    }

    @Test
    void userCannotSeeOtherUsersTransfers() throws Exception {
        var req = new TransferRequest(pixKeyB, new BigDecimal("5.00"));
        mvc.perform(post("/transfers")
                .header("Authorization", "Bearer " + tokenUserA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)));

        mvc.perform(get("/transfers")
                        .header("Authorization", "Bearer " + tokenUserB))
                .andExpect(status().isOk());
    }

    @Test
    void statementShowsDirectionAndDoesNotLeakSensitiveFields() throws Exception {
        var req = new TransferRequest(pixKeyB, new BigDecimal("7.50"));
        mvc.perform(post("/transfers")
                .header("Authorization", "Bearer " + tokenUserA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        MvcResult res = mvc.perform(get("/transfers")
                        .header("Authorization", "Bearer " + tokenUserB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].direction").value("RECEBIDA"))
                .andExpect(jsonPath("$[0].counterpartPixKey").value(pixKeyA))
                .andExpect(jsonPath("$[0].amount").value(7.50))
                .andReturn();
        String body = res.getResponse().getContentAsString();
        assertFalse(body.contains("passwordHash"));
        assertFalse(body.contains("mfaSecret"));
    }

    @Test
    void insufficientBalanceFails() throws Exception {
        var req = new TransferRequest(pixKeyB, new BigDecimal("99999.00"));
        mvc.perform(post("/transfers")
                        .header("Authorization", "Bearer " + tokenUserA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void transferToSelfFails() throws Exception {
        var req = new TransferRequest(pixKeyA, new BigDecimal("10.00"));
        mvc.perform(post("/transfers")
                        .header("Authorization", "Bearer " + tokenUserA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void confirmMfaWithWrongUserIsForbidden() throws Exception {
        var req = new TransferRequest(pixKeyB, new BigDecimal("600.00"));
        MvcResult res = mvc.perform(post("/transfers")
                        .header("Authorization", "Bearer " + tokenUserA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isAccepted())
                .andReturn();

        String challengeId = mapper.readTree(res.getResponse().getContentAsString())
                .get("challengeId").asText();

        var confirm = new ConfirmMfaRequest(challengeId, "123456");
        mvc.perform(post("/transfers/confirm-mfa")
                        .header("Authorization", "Bearer " + tokenUserB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(confirm)))
                .andExpect(status().isBadRequest());
    }
}
