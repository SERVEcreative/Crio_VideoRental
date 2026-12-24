package com.rahul.rentvideo.controller;

import com.rahul.rentvideo.dto.LoginRequest;
import com.rahul.rentvideo.dto.LoginResponse;
import com.rahul.rentvideo.dto.RegisterRequest;
import com.rahul.rentvideo.dto.UserResponse;
import com.rahul.rentvideo.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> registerUser(@Valid @RequestBody RegisterRequest payload) {
        UserResponse created = authService.register(payload);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> loginUser(@Valid @RequestBody LoginRequest payload) {
        return ResponseEntity.ok(authService.login(payload));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> currentProfile(Authentication authentication) {
        return ResponseEntity.ok(authService.getCurrentUser(authentication.getName()));
    }
}
