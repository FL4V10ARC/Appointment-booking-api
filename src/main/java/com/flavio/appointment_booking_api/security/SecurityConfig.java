
package com.flavio.appointment_booking_api.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

        private final JwtAuthenticationFilter jwtFilter;
        private final CorsConfigurationSource corsConfigurationSource;

        public SecurityConfig(
                        JwtAuthenticationFilter jwtFilter,
                        CorsConfigurationSource corsConfigurationSource) {
                this.jwtFilter = jwtFilter;
                this.corsConfigurationSource = corsConfigurationSource;
        }

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

                http
                                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                                .csrf(csrf -> csrf.disable())
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .exceptionHandling(exception -> exception
                                                .authenticationEntryPoint(
                                                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers(
                                                                "/auth/**",
                                                                "/v3/api-docs/**",
                                                                "/swagger-ui/**",
                                                                "/swagger-ui.html",
                                                                "/error")
                                                .permitAll()
                                                .requestMatchers(HttpMethod.POST, "/appointments")
                                                .hasAnyRole("CLIENT", "ADMIN")
                                                .requestMatchers(HttpMethod.GET, "/appointments/me")
                                                .hasRole("CLIENT")
                                                .requestMatchers(HttpMethod.GET, "/appointments")
                                                .hasRole("ADMIN")
                                                .requestMatchers(HttpMethod.GET, "/users")
                                                .hasRole("ADMIN")
                                                .requestMatchers(HttpMethod.DELETE, "/appointments/**")
                                                .hasAnyRole("CLIENT", "ADMIN")
                                                .anyRequest().authenticated())
                                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

                return http.build();
        }
}
