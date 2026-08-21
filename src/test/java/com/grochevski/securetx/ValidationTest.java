package com.grochevski.securetx;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grochevski.securetx.dto.AuthDtos.RegisterRequest;
import com.grochevski.securetx.dto.TransferDtos.TransferRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ValidationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @Test
    void invalidEmailRejected() throws Exception {
        var req = new RegisterRequest("not-an-email", "SenhaForte123!");
        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void zeroAmountTransferRejected() throws Exception {
        // precisa de token, mas validação acontece antes
        var req = new TransferRequest("abc123", new BigDecimal("0.00"));
        mvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void negativeAmountRejected() throws Exception {
        var req = new TransferRequest("abc123", new BigDecimal("-10.00"));
        mvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().is4xxClientError());
    }
}
