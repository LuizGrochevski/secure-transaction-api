package com.grochevski.securetx;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Garante que o perfil de produção lê tudo de variáveis de ambiente, sem valores padrão sensíveis. */
class ProdProfileConfigTest {

    private String prodYaml() throws Exception {
        return new ClassPathResource("application-prod.yml")
                .getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    void sensitiveValuesComeFromEnvironmentWithoutDefaults() throws Exception {
        String yaml = prodYaml();
        assertTrue(yaml.contains("url: ${DATABASE_URL}"));
        assertTrue(yaml.contains("username: ${DB_USER}"));
        assertTrue(yaml.contains("password: ${DB_PASSWORD}"));
        assertTrue(yaml.contains("secret: ${JWT_SECRET}"));
    }

    @Test
    void h2ConsoleIsDisabledInProduction() throws Exception {
        String yaml = prodYaml();
        assertTrue(yaml.contains("enabled: false"));
        assertFalse(yaml.contains("jdbc:h2"));
    }
}
