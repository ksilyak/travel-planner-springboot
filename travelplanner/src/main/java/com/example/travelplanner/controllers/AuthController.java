package com.example.travelplanner.controllers;

import com.example.travelplanner.config.auth.TokenProvider;
import com.example.travelplanner.domain.dto.JwtDto;
import com.example.travelplanner.domain.dto.LoginDto;
import com.example.travelplanner.domain.dto.RegisterDto;
import com.example.travelplanner.domain.dto.ResendVerificationDto;
import com.example.travelplanner.domain.entities.UserEntity;
import com.example.travelplanner.repositories.UserRepository;
import com.example.travelplanner.services.AuthService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final AuthService service;
    private final TokenProvider tokenService;
    private final UserRepository userRepository;

    public AuthController(AuthenticationManager authenticationManager, AuthService service, TokenProvider tokenService, UserRepository userRepository) {
        this.authenticationManager = authenticationManager;
        this.service = service;
        this.tokenService = tokenService;
        this.userRepository = userRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<Void> signUp(@RequestBody RegisterDto data) {
        service.signUp(data);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/login")
    public ResponseEntity<JwtDto> signIn(@RequestBody LoginDto data) {
        var usernamePassword = new UsernamePasswordAuthenticationToken(
                data.username(),
                data.password());

        var authUser = authenticationManager.authenticate(usernamePassword);
        var userDetails = (UserDetails) authUser.getPrincipal();

        UserEntity user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));
        var accessToken = tokenService.generateAccessToken((UserDetails) authUser.getPrincipal());
        ResponseCookie cookie = ResponseCookie.from("jwt_token", accessToken)
                .httpOnly(true)
                .path("/")
                .maxAge(Duration.ofHours(24))
                .sameSite("Lax")
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new JwtDto(accessToken, user.getId(), user.getEmail()));
    }

    @GetMapping("/verify-email")
    public ResponseEntity<Void> verifyEmail(@RequestParam String token) {
        try {
            service.verifyEmail(token);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create("/verify-email?status=success"))
                    .build();
        } catch (ResponseStatusException ex) {
            String reason = ex.getReason() != null ? ex.getReason() : "Invalid or expired verification link.";
            String encoded = URLEncoder.encode(reason, StandardCharsets.UTF_8);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create("/verify-email?status=error&message=" + encoded))
                    .build();
        }
    }

    @GetMapping("/confirm-email-change")
    public ResponseEntity<Void> confirmEmailChange(@RequestParam String token) {
        try {
            service.confirmEmailChange(token);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create("/profile?emailChanged=success"))
                    .build();
        } catch (ResponseStatusException ex) {
            String reason = ex.getReason() != null ? ex.getReason() : "Invalid or expired email change link.";
            String encoded = URLEncoder.encode(reason, StandardCharsets.UTF_8);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create("/profile?emailChanged=error&message=" + encoded))
                    .build();
        }
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<Void> resendVerification(@RequestBody ResendVerificationDto data) {
        service.resendVerificationEmail(data.email());
        return ResponseEntity.ok().build();
    }
}