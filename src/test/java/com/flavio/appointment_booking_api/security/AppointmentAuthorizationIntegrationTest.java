
package com.flavio.appointment_booking_api.security;

import com.flavio.appointment_booking_api.config.CorsConfig;
import com.flavio.appointment_booking_api.controller.AppointmentController;
import com.flavio.appointment_booking_api.service.AppointmentService;
import com.flavio.appointment_booking_api.controller.UserController;
import com.flavio.appointment_booking_api.dto.user.UserResponse;
import com.flavio.appointment_booking_api.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
                AppointmentController.class,
                UserController.class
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
class AppointmentAuthorizationIntegrationTest {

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

        private String createToken(String email, String role) {

                when(userDetailsService.loadUserByUsername(email))
                                .thenReturn(org.springframework.security.core.userdetails.User.builder()
                                                .username(email)
                                                .password("password")
                                                .roles(role)
                                                .build());

                return jwtService.generateToken(email);
        }

        @Test
        void shouldAllowClientToAccessOwnAppointments() throws Exception {

                String token = createToken("client@test.com", "CLIENT");

                when(appointmentService.myAppointments()).thenReturn(List.of());

                mockMvc.perform(get("/appointments/me")
                                .header("Authorization", "Bearer " + token))
                                .andExpect(status().isOk());
        }

        @Test
        void shouldDenyAdminAccessToOwnAppointmentsEndpoint() throws Exception {

                String token = createToken("admin@test.com", "ADMIN");

                mockMvc.perform(get("/appointments/me")
                                .header("Authorization", "Bearer " + token))
                                .andExpect(status().isForbidden());
        }

        @Test
        void shouldAllowAdminToAccessAllAppointments() throws Exception {

                String token = createToken("admin@test.com", "ADMIN");

                when(appointmentService.all()).thenReturn(List.of());

                mockMvc.perform(get("/appointments")
                                .header("Authorization", "Bearer " + token))
                                .andExpect(status().isOk());
        }

        @Test
        void shouldDenyClientAccessToAllAppointmentsEndpoint() throws Exception {

                String token = createToken("client@test.com", "CLIENT");

                mockMvc.perform(get("/appointments")
                                .header("Authorization", "Bearer " + token))
                                .andExpect(status().isForbidden());
        }

        @Test
        void shouldAllowClientToCreateAppointment() throws Exception {

                String token = createToken("client@test.com", "CLIENT");

                mockMvc.perform(post("/appointments")
                                .header("Authorization", "Bearer " + token)
                                .contentType("application/json")
                                .content("""
                                                {
                                                    "appointmentTime": "2030-12-01T10:00:00"
                                                }
                                                """))
                                .andExpect(status().isCreated());
        }

        @Test
        void shouldAllowAdminToCreateAppointmentForClient() throws Exception {

                String token = createToken("admin@test.com", "ADMIN");

                mockMvc.perform(post("/appointments")
                                .header("Authorization", "Bearer " + token)
                                .contentType("application/json")
                                .content("""
                                                {
                                                    "appointmentTime": "2030-12-01T10:00:00",
                                                    "clientId": 2
                                                }
                                                """))
                                .andExpect(status().isCreated());
        }

        @Test
        void shouldAllowAdminToAccessAllClients() throws Exception {

                String token = createToken("admin@test.com", "ADMIN");

                when(userService.findAllClients()).thenReturn(List.of(
                                new UserResponse(1L, "Client Test", "client@test.com")));

                mockMvc.perform(get("/users")
                                .header("Authorization", "Bearer " + token))
                                .andExpect(status().isOk());
        }

        @Test
        void shouldDenyClientAccessToAllClients() throws Exception {

                String token = createToken("client@test.com", "CLIENT");

                mockMvc.perform(get("/users")
                                .header("Authorization", "Bearer " + token))
                                .andExpect(status().isForbidden());
        }

        @Test
        void shouldReturnUnauthorizedWhenAccessingUsersWithoutToken() throws Exception {

                mockMvc.perform(get("/users"))
                                .andExpect(status().isUnauthorized());
        }
}
