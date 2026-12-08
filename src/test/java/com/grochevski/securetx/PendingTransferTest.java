package com.grochevski.securetx;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grochevski.securetx.domain.User;
import com.grochevski.securetx.dto.AuthDtos.RegisterRequest;
import com.grochevski.securetx.dto.TransferDtos.ConfirmMfaRequest;
import com.grochevski.securetx.dto.TransferDtos.TransferRequest;
import com.grochevski.securetx.repository.AccountRepository;
import com.grochevski.securetx.repository.TransferRepository;
import com.grochevski.securetx.repository.UserRepository;
import com.grochevski.securetx.service.MfaService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Sem @Transactional: cada requisição confirma a própria transação, como em produção. */
@SpringBootTest
@AutoConfigureMockMvc
class PendingTransferTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository userRepo;
    @Autowired AccountRepository accountRepo;
    @Autowired TransferRepository transferRepo;

    private String senderToken;
    private String recipientToken;
    private Long senderId;
    private Long recipientId;
    private String recipientPixKey;
    private String secret;

    @BeforeEach
    void setUp() throws Exception {
        String sender = "origem-" + UUID.randomUUID() + "@test.com";
        String recipient = "destino-" + UUID.randomUUID() + "@test.com";
        senderToken = register(sender);
        recipientToken = register(recipient);
        User user = userRepo.findByEmail(sender).orElseThrow();
        secret = new MfaService().generateSecret();
        user.setMfaSecret(secret);
        user.setMfaEnabled(true);
        userRepo.save(user);
        senderId = user.getId();
        recipientId = userRepo.findByEmail(recipient).orElseThrow().getId();
        recipientPixKey = accountRepo.findByUserId(recipientId).orElseThrow().getPixKey();
    }

    @Test
    void pendingTransferCreditsNothingAndIsHiddenFromRecipientUntilConfirmed() throws Exception {
        String body = send("600.00").andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();

        assertBalances("1000.00", "1000.00");
        statement(recipientToken).andExpect(jsonPath("$.length()").value(0));
        statement(senderToken).andExpect(jsonPath("$[0].status").value("PENDING_MFA"));

        String code = new DefaultCodeGenerator()
                .generate(secret, Math.floorDiv(Instant.now().getEpochSecond(), 30));
        String challengeId = mapper.readTree(body).get("challengeId").asText();
        postJson("/transfers/confirm-mfa", senderToken, new ConfirmMfaRequest(challengeId, code))
                .andExpect(status().isOk());

        assertBalances("400.00", "1600.00");
        statement(recipientToken).andExpect(jsonPath("$[0].status").value("COMPLETED"));
    }

    @Test
    void identicalTransferWithinFiveSecondsIsRejected() throws Exception {
        send("10.00").andExpect(status().isOk());
        send("10.00").andExpect(status().isConflict());

        assertBalances("990.00", "1010.00");
        assertEquals(1, transferRepo.findByUserId(senderId).size());
    }

    private ResultActions send(String amount) throws Exception {
        return postJson("/transfers", senderToken,
                new TransferRequest(recipientPixKey, new BigDecimal(amount)));
    }

    private ResultActions statement(String token) throws Exception {
        return mvc.perform(get("/transfers").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private ResultActions postJson(String path, String token, Object body) throws Exception {
        return mvc.perform(post(path)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(body)));
    }

    private String register(String email) throws Exception {
        String body = mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new RegisterRequest(email, "SenhaForte123!"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("accessToken").asText();
    }

    private void assertBalances(String sender, String recipient) {
        assertEquals(0, new BigDecimal(sender)
                .compareTo(accountRepo.findByUserId(senderId).orElseThrow().getBalance()));
        assertEquals(0, new BigDecimal(recipient)
                .compareTo(accountRepo.findByUserId(recipientId).orElseThrow().getBalance()));
    }
}
