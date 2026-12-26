package com.flavio.appointment_booking_api.controller;

import com.flavio.appointment_booking_api.dto.user.UserResponse;
import com.flavio.appointment_booking_api.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/users")
@Tag(name = "Users", description = "User management endpoints")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @Operation(summary = "List all clients (ADMIN only)")
    @GetMapping
    public ResponseEntity<List<UserResponse>> findAllClients() {
        return ResponseEntity.ok(service.findAllClients());
    }
}
