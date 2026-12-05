package com.grochevski.securetx;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grochevski.securetx.dto.AuthDtos.*;
import com.grochevski.securetx.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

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
        String access = mapper.readTree(body).get("accessToken").asText();
        String refresh = mapper.readTree(body).get("refreshToken").asText();

        mvc.perform(get("/accounts/me").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk());
        mvc.perform(get("/accounts/me").header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized());
    }
}
