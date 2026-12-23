package com.flavio.appointment_booking_api.service;

import com.flavio.appointment_booking_api.dto.appointment.AppointmentResponse;
import com.flavio.appointment_booking_api.dto.appointment.CreateAppointmentRequest;
import com.flavio.appointment_booking_api.entity.Appointment;
import com.flavio.appointment_booking_api.entity.User;
import com.flavio.appointment_booking_api.exception.BusinessException;
import com.flavio.appointment_booking_api.repository.AppointmentRepository;
import com.flavio.appointment_booking_api.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            UserRepository userRepository) {
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
    }

    private User getAuthenticatedUser() {
        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException(
                        "Authenticated user not found",
                        HttpStatus.UNAUTHORIZED));
    }

    private boolean isAdmin() {
        return SecurityContextHolder.getContext()
                .getAuthentication()
                .getAuthorities()
                .stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }

    public AppointmentResponse create(CreateAppointmentRequest request) {

        if (request.appointmentTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException(
                    "Cannot schedule in the past",
                    HttpStatus.BAD_REQUEST);
        }

        if (appointmentRepository.existsByAppointmentTimeAndStatus(
                request.appointmentTime(),
                "SCHEDULED")) {
            throw new BusinessException(
                    "Time slot already taken",
                    HttpStatus.CONFLICT);
        }

        User authenticatedUser = getAuthenticatedUser();
        User client;

        if (isAdmin()) {

            if (request.clientId() == null) {
                throw new BusinessException(
                        "clientId is required for ADMIN",
                        HttpStatus.BAD_REQUEST);
            }

            client = userRepository.findById(request.clientId())
                    .orElseThrow(() -> new BusinessException(
                            "Client not found",
                            HttpStatus.NOT_FOUND));

            if (client.getRole() == null
                    || !client.getRole().name().equals("CLIENT")) {
                throw new BusinessException(
                        "Appointment must be assigned to a CLIENT",
                        HttpStatus.BAD_REQUEST);
            }

        } else {

            if (request.clientId() != null) {
                throw new BusinessException(
                        "CLIENT cannot choose another client",
                        HttpStatus.FORBIDDEN);
            }

            client = authenticatedUser;
        }

        Appointment appointment = Appointment.builder()
                .client(client)
                .appointmentTime(request.appointmentTime())
                .status("SCHEDULED")
                .createdAt(LocalDateTime.now())
                .build();

        Appointment saved = appointmentRepository.save(appointment);

        return new AppointmentResponse(
                saved.getId(),
                client.getEmail(),
                saved.getAppointmentTime(),
                saved.getStatus());
    }

    public List<AppointmentResponse> myAppointments() {
        User client = getAuthenticatedUser();

        return appointmentRepository.findByClient(client)
                .stream()
                .map(appointment -> new AppointmentResponse(
                        appointment.getId(),
                        appointment.getClient().getEmail(),
                        appointment.getAppointmentTime(),
                        appointment.getStatus()))
                .toList();
    }

    public List<AppointmentResponse> all() {
        return appointmentRepository.findAll()
                .stream()
                .map(appointment -> new AppointmentResponse(
                        appointment.getId(),
                        appointment.getClient().getEmail(),
                        appointment.getAppointmentTime(),
                        appointment.getStatus()))
                .toList();
    }

    public void cancel(Long id) {
        User user = getAuthenticatedUser();

        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new BusinessException(
                        "Appointment not found",
                        HttpStatus.NOT_FOUND));

        boolean isOwner = appointment.getClient().getId().equals(user.getId());
        boolean admin = isAdmin();

        if (!isOwner && !admin) {
            throw new BusinessException(
                    "Not allowed to cancel this appointment",
                    HttpStatus.FORBIDDEN);
        }

        appointment.setStatus("CANCELED");
        appointmentRepository.save(appointment);
    }
}
