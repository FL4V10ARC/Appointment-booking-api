package com.flavio.appointment_booking_api.service;

import com.flavio.appointment_booking_api.dto.appointment.CreateAppointmentRequest;
import com.flavio.appointment_booking_api.entity.Appointment;
import com.flavio.appointment_booking_api.entity.User;
import com.flavio.appointment_booking_api.enums.Role;
import com.flavio.appointment_booking_api.exception.BusinessException;
import com.flavio.appointment_booking_api.repository.AppointmentRepository;
import com.flavio.appointment_booking_api.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class AppointmentServiceTest {

        @Mock
        private AppointmentRepository appointmentRepository;

        @Mock
        private UserRepository userRepository;

        @InjectMocks
        private AppointmentService appointmentService;

        private User mockUser;

        @BeforeEach
        void setup() {
                MockitoAnnotations.openMocks(this);

                mockUser = new User();
                mockUser.setId(1L);
                mockUser.setEmail("flavio@email.com");
                mockUser.setRole(Role.CLIENT);

                SecurityContextHolder.getContext().setAuthentication(
                                new UsernamePasswordAuthenticationToken(
                                                mockUser.getEmail(),
                                                null,
                                                List.of(new SimpleGrantedAuthority("ROLE_CLIENT"))));

                when(userRepository.findByEmail(mockUser.getEmail()))
                                .thenReturn(Optional.of(mockUser));
        }

        @AfterEach
        void tearDown() {
                SecurityContextHolder.clearContext();
        }

        @Test
        void shouldCreateAppointmentSuccessfully() {

                CreateAppointmentRequest request = new CreateAppointmentRequest(
                                LocalDateTime.now().plusDays(1),
                                null);

                when(appointmentRepository.existsByAppointmentTimeAndStatus(any(), any()))
                                .thenReturn(false);

                when(appointmentRepository.save(any()))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                assertDoesNotThrow(() -> appointmentService.create(request));

                verify(appointmentRepository, times(1)).save(argThat(
                                appointment -> appointment.getClient().equals(mockUser)));
        }

        @Test
        void shouldAllowAdminToCreateAppointmentForClient() {

                User admin = mockUser;
                admin.setRole(Role.ADMIN);

                User client = new User();
                client.setId(2L);
                client.setEmail("cliente@email.com");
                client.setRole(Role.CLIENT);

                SecurityContextHolder.getContext().setAuthentication(
                                new UsernamePasswordAuthenticationToken(
                                                admin.getEmail(),
                                                null,
                                                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));

                when(appointmentRepository.existsByAppointmentTimeAndStatus(any(), any()))
                                .thenReturn(false);

                when(userRepository.findById(2L))
                                .thenReturn(Optional.of(client));

                when(appointmentRepository.save(any()))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                CreateAppointmentRequest request = new CreateAppointmentRequest(
                                LocalDateTime.now().plusDays(1),
                                2L);

                assertDoesNotThrow(() -> appointmentService.create(request));

                verify(appointmentRepository).save(argThat(
                                appointment -> appointment.getClient().equals(client)));
        }

        @Test
        void shouldThrowNotFoundWhenAdminProvidesNonExistingClientId() {

                mockUser.setRole(Role.ADMIN);

                SecurityContextHolder.getContext().setAuthentication(
                                new UsernamePasswordAuthenticationToken(
                                                mockUser.getEmail(),
                                                null,
                                                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));

                when(appointmentRepository.existsByAppointmentTimeAndStatus(any(), any()))
                                .thenReturn(false);

                when(userRepository.findById(999L))
                                .thenReturn(Optional.empty());

                CreateAppointmentRequest request = new CreateAppointmentRequest(
                                LocalDateTime.now().plusDays(1),
                                999L);

                BusinessException exception = assertThrows(
                                BusinessException.class,
                                () -> appointmentService.create(request));

                assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());

                verify(appointmentRepository, never()).save(any());
        }

        @Test
        void shouldThrowBadRequestWhenAdminProvidesAnotherAdminId() {

                mockUser.setRole(Role.ADMIN);

                SecurityContextHolder.getContext().setAuthentication(
                                new UsernamePasswordAuthenticationToken(
                                                mockUser.getEmail(),
                                                null,
                                                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));

                User anotherAdmin = new User();
                anotherAdmin.setId(2L);
                anotherAdmin.setEmail("anotheradmin@email.com");
                anotherAdmin.setRole(Role.ADMIN);

                when(appointmentRepository.existsByAppointmentTimeAndStatus(any(), any()))
                                .thenReturn(false);

                when(userRepository.findById(2L))
                                .thenReturn(Optional.of(anotherAdmin));

                CreateAppointmentRequest request = new CreateAppointmentRequest(
                                LocalDateTime.now().plusDays(1),
                                2L);

                BusinessException exception = assertThrows(
                                BusinessException.class,
                                () -> appointmentService.create(request));

                assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());

                verify(appointmentRepository, never()).save(any());
        }

        @Test
        void shouldThrowExceptionWhenAdminDoesNotProvideClientId() {

                mockUser.setRole(Role.ADMIN);

                SecurityContextHolder.getContext().setAuthentication(
                                new UsernamePasswordAuthenticationToken(
                                                mockUser.getEmail(),
                                                null,
                                                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));

                CreateAppointmentRequest request = new CreateAppointmentRequest(
                                LocalDateTime.now().plusDays(1),
                                null);

                when(appointmentRepository.existsByAppointmentTimeAndStatus(any(), any()))
                                .thenReturn(false);

                assertThrows(
                                BusinessException.class,
                                () -> appointmentService.create(request));

                verify(appointmentRepository, never()).save(any());
        }

        @Test
        void shouldThrowExceptionWhenClientTriesToChooseAnotherClient() {

                CreateAppointmentRequest request = new CreateAppointmentRequest(
                                LocalDateTime.now().plusDays(1),
                                2L);

                when(appointmentRepository.existsByAppointmentTimeAndStatus(any(), any()))
                                .thenReturn(false);

                assertThrows(
                                BusinessException.class,
                                () -> appointmentService.create(request));

                verify(appointmentRepository, never()).save(any());
        }

        @Test
        void shouldThrowExceptionWhenDateIsInPast() {

                CreateAppointmentRequest request = new CreateAppointmentRequest(
                                LocalDateTime.now().minusDays(1),
                                null);

                assertThrows(
                                BusinessException.class,
                                () -> appointmentService.create(request));
        }

        @Test
        void shouldThrowExceptionWhenTimeSlotIsTaken() {

                CreateAppointmentRequest request = new CreateAppointmentRequest(
                                LocalDateTime.now().plusDays(1),
                                null);

                when(appointmentRepository.existsByAppointmentTimeAndStatus(any(), any()))
                                .thenReturn(true);

                assertThrows(
                                BusinessException.class,
                                () -> appointmentService.create(request));
        }

        @Test
        void shouldCancelAppointmentWhenUserIsOwner() {

                Appointment appointment = new Appointment();
                appointment.setId(1L);
                appointment.setClient(mockUser);
                appointment.setStatus("SCHEDULED");

                when(appointmentRepository.findById(1L))
                                .thenReturn(Optional.of(appointment));

                assertDoesNotThrow(() -> appointmentService.cancel(1L));

                assertEquals("CANCELED", appointment.getStatus());
                verify(appointmentRepository, times(1)).save(appointment);
        }

        @Test
        void shouldThrowExceptionWhenUserIsNotOwnerAndNotAdmin() {

                User otherUser = new User();
                otherUser.setId(2L);
                otherUser.setEmail("other@email.com");

                Appointment appointment = new Appointment();
                appointment.setId(1L);
                appointment.setClient(otherUser);
                appointment.setStatus("SCHEDULED");

                when(appointmentRepository.findById(1L))
                                .thenReturn(Optional.of(appointment));

                assertThrows(
                                BusinessException.class,
                                () -> appointmentService.cancel(1L));

                verify(appointmentRepository, never()).save(any());
        }

        @Test
        void shouldCancelAppointmentWhenUserIsAdmin() {

                User otherUser = new User();
                otherUser.setId(2L);
                otherUser.setEmail("other@email.com");

                Appointment appointment = new Appointment();
                appointment.setId(1L);
                appointment.setClient(otherUser);
                appointment.setStatus("SCHEDULED");

                SecurityContextHolder.getContext().setAuthentication(
                                new UsernamePasswordAuthenticationToken(
                                                mockUser.getEmail(),
                                                null,
                                                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));

                when(appointmentRepository.findById(1L))
                                .thenReturn(Optional.of(appointment));

                assertDoesNotThrow(() -> appointmentService.cancel(1L));

                assertEquals("CANCELED", appointment.getStatus());
                verify(appointmentRepository, times(1)).save(appointment);
        }
}
