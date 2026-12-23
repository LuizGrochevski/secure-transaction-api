package com.grochevski.securetx;

import tools.jackson.databind.ObjectMapper;
import com.grochevski.securetx.dto.AuthDtos.*;
import com.grochevski.securetx.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository userRepo;

    @Test
    void registerCreatesUserAndReturnsTokens() throws Exception {
        var req = new RegisterRequest("test1@example.com", "SenhaForte123!");
        MvcResult result = mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();

        assertTrue(userRepo.existsByEmail("test1@example.com"));
    }

    @Test
    void registerDuplicateEmailFails() throws Exception {
        var req = new RegisterRequest("dup@example.com", "SenhaForte123!");
        mvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        mvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void loginWithValidCredentialsReturnsTokens() throws Exception {
        var reg = new RegisterRequest("login@example.com", "SenhaForte123!");
        mvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(reg)));

        var login = new LoginRequest("login@example.com", "SenhaForte123!");
        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void loginWithWrongPasswordFails() throws Exception {
        var reg = new RegisterRequest("wrong@example.com", "SenhaForte123!");
        mvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(reg)));

        var login = new LoginRequest("wrong@example.com", "senhaerrada");
        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(login)))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void shortPasswordRejected() throws Exception {
        var req = new RegisterRequest("short@example.com", "curta");
        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refreshTokenIsRejectedAsAccessToken() throws Exception {
        var req = new RegisterRequest("refresh@example.com", "SenhaForte123!");
        String body = mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String access = mapper.readTree(body).get("accessToken").asString();
        String refresh = mapper.readTree(body).get("refreshToken").asString();

        mvc.perform(get("/accounts/me").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk());
        mvc.perform(get("/accounts/me").header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registerAcceptsPasswordWithExactly72Bytes() throws Exception {
        register("bcrypt72@example.com", "a".repeat(72)).andExpect(status().isOk());
    }

    @Test
    void registerRejectsPasswordLongerThan72Characters() throws Exception {
        register("bcrypt73@example.com", "a".repeat(73)).andExpect(status().isBadRequest());
        assertFalse(userRepo.existsByEmail("bcrypt73@example.com"));
    }

    /** 40 caracteres, mas 80 bytes em UTF-8: passa no @Size e precisa ser barrada no serviço. */
    @Test
    void registerRejectsPasswordLongerThan72Bytes() throws Exception {
        register("bcryptutf8@example.com", "\u00e7".repeat(40))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("password: deve ter no máximo 72 bytes"));
        assertFalse(userRepo.existsByEmail("bcryptutf8@example.com"));
    }

    private ResultActions register(String email, String password) throws Exception {
        return mvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(new RegisterRequest(email, password))));
    }
}
