
package com.flavio.appointment_booking_api.security;

import com.flavio.appointment_booking_api.config.CorsConfig;
import com.flavio.appointment_booking_api.controller.TestController;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.TestPropertySource;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TestController.class)
@AutoConfigureMockMvc
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        CorsConfig.class,
        JwtService.class
})

@TestPropertySource(properties = {
        "jwt.secret=01234567890123456789012345678901",
        "jwt.expiration=86400000"
})

class JwtAuthenticationIntegrationTest {

    private static final String TEST_SECRET =
            "01234567890123456789012345678901";

    private static final SecretKey TEST_KEY =
            Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    @Test
    void shouldReturnUnauthorizedWhenTokenIsMissing() throws Exception {

        mockMvc.perform(get("/secure"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnUnauthorizedWhenTokenIsInvalid() throws Exception {

        mockMvc.perform(get("/secure")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowAccessWhenTokenIsValid() throws Exception {

        String token = jwtService.generateToken("user@test.com");

        when(userDetailsService.loadUserByUsername("user@test.com"))
                .thenReturn(org.springframework.security.core.userdetails.User.builder()
                        .username("user@test.com")
                        .password("password")
                        .roles("CLIENT")
                        .build());

        mockMvc.perform(get("/secure")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string("Access granted!"));
    }

    @Test
    void shouldAllowPublicEndpointWithoutToken() throws Exception {

        mockMvc.perform(get("/test"))
                .andExpect(status().isOk())
                .andExpect(content().string("API is running!"));
    }

    @Test
    void shouldReturnUnauthorizedWhenTokenIsExpired() throws Exception {

        String expiredToken = Jwts.builder()
                .setSubject("user@test.com")
                .setIssuedAt(new Date(System.currentTimeMillis() - 120000))
                .setExpiration(new Date(System.currentTimeMillis() - 60000))
                .signWith(TEST_KEY, SignatureAlgorithm.HS256)
                .compact();

        mockMvc.perform(get("/secure")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnUnauthorizedWhenTokenHasInvalidSignature() throws Exception {

        SecretKey anotherKey = Keys.hmacShaKeyFor(
                "abcdefghijklmnopqrstuvwxyz123456".getBytes(StandardCharsets.UTF_8));

        String tokenWithInvalidSignature = Jwts.builder()
                .setSubject("user@test.com")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 60000))
                .signWith(anotherKey, SignatureAlgorithm.HS256)
                .compact();

        mockMvc.perform(get("/secure")
                        .header("Authorization", "Bearer " + tokenWithInvalidSignature))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectTokenWithDifferentUsername() throws Exception {

        String token = jwtService.generateToken("user@test.com");

        when(userDetailsService.loadUserByUsername("user@test.com"))
                .thenReturn(org.springframework.security.core.userdetails.User.builder()
                        .username("another@test.com")
                        .password("password")
                        .roles("CLIENT")
                        .build());

        mockMvc.perform(get("/secure")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }
}
