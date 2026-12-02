package ru.spbpu.tails.auth.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import ru.spbpu.tails.auth.service.AuthService;
import ru.spbpu.tails.auth.dto.request.LoginRequest;
import ru.spbpu.tails.auth.dto.response.LoginResponse;
import ru.spbpu.tails.auth.dto.request.RegisterShelterRequest;
import ru.spbpu.tails.auth.dto.response.RegisterShelterResponse;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/register-shelter")
    public ResponseEntity<RegisterShelterResponse> registerShelter(
            @Valid @RequestBody RegisterShelterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.createRegistrationRequest(request));
    }
}