package com.grochevski.securetx;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** O front-end estático precisa abrir sem token; os dados continuam protegidos pela API. */
@SpringBootTest
@AutoConfigureMockMvc
class StaticFrontendTest {

    @Autowired MockMvc mvc;

    @ParameterizedTest
    @ValueSource(strings = {
        "/index.html", "/cadastro.html", "/painel.html", "/mfa.html",
        "/css/style.css", "/js/api.js", "/js/login.js", "/js/cadastro.js",
        "/js/painel.js", "/js/mfa.js", "/js/vendor/qrcode-generator-1.4.4.js"
    })
    void staticFilesArePublic(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isOk());
    }

    @Test
    void rootServesLoginPage() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(forwardedUrl("index.html"));
    }

    @Test
    void loginPageIsInPortuguese() throws Exception {
        mvc.perform(get("/index.html"))
                .andExpect(content().string(containsString("lang=\"pt-BR\"")))
                .andExpect(content().string(containsString("js/api.js")));
    }

    @Test
    void apiStillRequiresToken() throws Exception {
        mvc.perform(get("/accounts/me")).andExpect(status().isUnauthorized());
    }
}
