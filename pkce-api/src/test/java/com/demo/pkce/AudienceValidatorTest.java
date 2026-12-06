package com.demo.pkce;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AudienceValidatorTest {

    private final AudienceValidator validator = new AudienceValidator("pkce-api");

    @Test
    void acceptsTokenIssuedForThisApi() {
        Jwt token = Jwt.withTokenValue("t")
                .header("alg", "none")
                .claim("sub", "someone")
                .audience(List.of("pkce-api"))
                .build();

        OAuth2TokenValidatorResult result = validator.validate(token);

        assertFalse(result.hasErrors());
    }

    @Test
    void acceptsTokenWhenThisApiIsOneOfSeveralAudiences() {
        Jwt token = Jwt.withTokenValue("t")
                .header("alg", "none")
                .claim("sub", "someone")
                .audience(List.of("account", "pkce-api"))
                .build();

        assertFalse(validator.validate(token).hasErrors());
    }

    @Test
    void rejectsTokenIssuedForAnotherAudience() {
        Jwt token = Jwt.withTokenValue("t")
                .header("alg", "none")
                .claim("sub", "someone")
                .audience(List.of("account"))
                .build();

        assertTrue(validator.validate(token).hasErrors());
    }

    @Test
    void rejectsTokenWithoutAudience() {
        Jwt token = Jwt.withTokenValue("t")
                .header("alg", "none")
                .claim("sub", "someone")
                .build();

        assertTrue(validator.validate(token).hasErrors());
    }
}
