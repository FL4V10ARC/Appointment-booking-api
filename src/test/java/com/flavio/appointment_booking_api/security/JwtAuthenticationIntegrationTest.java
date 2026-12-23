package com.flavio.appointment_booking_api.security;

import com.flavio.appointment_booking_api.config.CorsConfig;
import com.flavio.appointment_booking_api.controller.AppointmentController;
import com.flavio.appointment_booking_api.controller.AuthController;
import com.flavio.appointment_booking_api.dto.auth.LoginRequest;
import com.flavio.appointment_booking_api.service.AppointmentService;
import com.flavio.appointment_booking_api.service.UserService;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
                AppointmentController.class,
                AuthController.class
})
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

        private static final String TEST_SECRET = "01234567890123456789012345678901";

        private static final SecretKey TEST_KEY = Keys.hmacShaKeyFor(
                        TEST_SECRET.getBytes(StandardCharsets.UTF_8));

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private JwtService jwtService;

        @MockitoBean
        private CustomUserDetailsService userDetailsService;

        @MockitoBean
        private AppointmentService appointmentService;

        @MockitoBean
        private UserService userService;

        @Test
        void shouldReturnUnauthorizedWhenTokenIsMissing() throws Exception {

                mockMvc.perform(get("/appointments/me"))
                                .andExpect(status().isUnauthorized());
        }

        @Test
        void shouldReturnUnauthorizedWhenTokenIsInvalid() throws Exception {

                mockMvc.perform(get("/appointments/me")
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

                when(appointmentService.myAppointments()).thenReturn(List.of());

                mockMvc.perform(get("/appointments/me")
                                .header("Authorization", "Bearer " + token))
                                .andExpect(status().isOk());
        }

        @Test
        void shouldAllowPublicAuthEndpointWithoutToken() throws Exception {

                when(userService.login(any(LoginRequest.class))).thenReturn(null);

                mockMvc.perform(post("/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {
                                                    "email": "user@test.com",
                                                    "password": "password123"
                                                }
                                                """))
                                .andExpect(status().isOk());

                verify(userService).login(any(LoginRequest.class));
        }

        @Test
        void shouldReturnUnauthorizedWhenTokenIsExpired() throws Exception {

                String expiredToken = Jwts.builder()
                                .setSubject("user@test.com")
                                .setIssuedAt(new Date(System.currentTimeMillis() - 120000))
                                .setExpiration(new Date(System.currentTimeMillis() - 60000))
                                .signWith(TEST_KEY, SignatureAlgorithm.HS256)
                                .compact();

                mockMvc.perform(get("/appointments/me")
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

                mockMvc.perform(get("/appointments/me")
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

                mockMvc.perform(get("/appointments/me")
                                .header("Authorization", "Bearer " + token))
                                .andExpect(status().isUnauthorized());
        }
}
