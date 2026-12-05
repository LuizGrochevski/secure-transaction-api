package com.grochevski.securetx;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grochevski.securetx.dto.AuthDtos.LoginRequest;
import com.grochevski.securetx.dto.AuthDtos.RegisterRequest;
import com.grochevski.securetx.dto.TransferDtos.TransferRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Todas as respostas de erro seguem { status, message, timestamp } com mensagem em português. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ErrorHandlingTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @Test
    void validationErrorReturns400InStandardFormat() throws Exception {
        assertStandard(postJson("/auth/register", new RegisterRequest("nao-e-email", "SenhaForte123!"), null), 400)
                .andExpect(jsonPath("$.message").value("email: deve ser um e-mail válido"));
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        assertStandard(mvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON).content("{ isto não é json")), 400);
    }

    @Test
    void missingTokenReturns401() throws Exception {
        assertStandard(mvc.perform(get("/transfers")), 401);
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        String email = register();
        assertStandard(postJson("/auth/login", new LoginRequest(email, "SenhaErrada123!"), null), 401)
                .andExpect(jsonPath("$.message").value("E-mail ou senha inválidos"));
    }

    @Test
    void unknownPixKeyReturns404() throws Exception {
        String token = login(register());
        assertStandard(postJson("/transfers", new TransferRequest("naoexiste", new BigDecimal("10.00")), token), 404)
                .andExpect(jsonPath("$.message").value("Chave PIX de destino não encontrada"));
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        String email = register();
        assertStandard(postJson("/auth/register", new RegisterRequest(email, "SenhaForte123!"), null), 409)
                .andExpect(jsonPath("$.message").value("E-mail já cadastrado"));
    }

    @Test
    void amountWithMoreThanTwoDecimalsReturns400() throws Exception {
        String token = login(register());
        assertStandard(postJson("/transfers", new TransferRequest("qualquer", new BigDecimal("10.001")), token), 400);
    }

    private ResultActions assertStandard(ResultActions actions, int expectedStatus) throws Exception {
        return actions
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.status").value(expectedStatus))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    private String register() throws Exception {
        String email = "erro-" + UUID.randomUUID() + "@test.com";
        postJson("/auth/register", new RegisterRequest(email, "SenhaForte123!"), null)
                .andExpect(status().isOk());
        return email;
    }

    private String login(String email) throws Exception {
        String body = postJson("/auth/login", new LoginRequest(email, "SenhaForte123!"), null)
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("accessToken").asText();
    }

    private ResultActions postJson(String url, Object body, String token) throws Exception {
        var req = post(url).contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(body));
        if (token != null) {
            req = req.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(req);
    }
}
