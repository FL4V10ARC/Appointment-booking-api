package com.flavio.appointment_booking_api.repository;
import com.flavio.appointment_booking_api.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import com.flavio.appointment_booking_api.enums.Role;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findAllByRole(Role role);
}