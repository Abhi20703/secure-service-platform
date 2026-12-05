package com.demo.pkce;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ApiController.class)
@Import(SecurityConfig.class)
class ApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    // Satisfies the resource server config without contacting Keycloak.
    @MockitoBean
    private JwtDecoder jwtDecoder;

    // ---- /api/home ----

    @Test
    void homeWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/home"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void homeWithValidJwtReturns200AndUsername() throws Exception {
        mockMvc.perform(get("/api/home")
                        .with(jwt().jwt(token -> token.claim("preferred_username", "alice"))))
                .andExpect(status().isOk())
                .andExpect(content().string("Hello, alice"));
    }

    // ---- /api/admin ----

    @Test
    void adminWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/admin"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminAsUserRoleReturns403() throws Exception {
        mockMvc.perform(get("/api/admin")
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("ROLE_user"))
                                .jwt(token -> token.claim("preferred_username", "bob"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminAsAdminRoleReturns200() throws Exception {
        mockMvc.perform(get("/api/admin")
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("ROLE_admin"))
                                .jwt(token -> token.claim("preferred_username", "carol"))))
                .andExpect(status().isOk())
                .andExpect(content().string("Admin area, welcome carol"));
    }

    // ---- role mapping from the Keycloak token ----

    @Test
    void converterMapsRealmRolesToSpringAuthorities() {
        Jwt token = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("realm_access", Map.of("roles", List.of("admin", "user")))
                .build();

        AbstractAuthenticationToken authentication = jwtAuthenticationConverter.convert(token);

        List<String> roles = authentication.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .filter(a -> a.startsWith("ROLE_"))
                .toList();
        assertTrue(roles.contains("ROLE_admin"));
        assertTrue(roles.contains("ROLE_user"));
        assertEquals(2, roles.size());
    }

    @Test
    void converterGivesNoAuthoritiesWhenRolesClaimIsMissing() {
        Jwt token = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("sub", "someone")
                .build();

        AbstractAuthenticationToken authentication = jwtAuthenticationConverter.convert(token);

        assertFalse(authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().startsWith("ROLE_")));
    }

    // ---- CORS ----

    @Test
    void preflightFromAllowedOriginIsAccepted() throws Exception {
        mockMvc.perform(options("/api/home")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    void preflightFromUnknownOriginIsRejected() throws Exception {
        mockMvc.perform(options("/api/home")
                        .header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}
