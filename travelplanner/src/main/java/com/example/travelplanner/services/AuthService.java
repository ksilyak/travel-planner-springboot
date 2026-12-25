package com.example.travelplanner.services;

import com.example.travelplanner.domain.dto.RegisterDto;
import com.example.travelplanner.domain.entities.EmailTokenEntity;
import com.example.travelplanner.domain.entities.UserEntity;
import com.example.travelplanner.repositories.EmailTokenRepository;
import com.example.travelplanner.repositories.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService implements UserDetailsService {

    private final UserRepository repository;
    private final EmailTokenRepository emailTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    public AuthService(UserRepository repository,
                       EmailTokenRepository emailTokenRepository,
                       PasswordEncoder passwordEncoder,
                       EmailService emailService) {
        this.repository = repository;
        this.emailTokenRepository = emailTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        return repository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }

    @Transactional
    public void signUp(RegisterDto data) {
        if (repository.findByUsername(data.username()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken.");
        }
        if (repository.findByEmail(data.email()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered.");
        }

        String encryptedPassword = passwordEncoder.encode(data.password());

        UserEntity newUser = new UserEntity();
        newUser.setUsername(data.username());
        newUser.setEmail(data.email());
        newUser.setPassword(encryptedPassword);
        newUser.setEmailVerified(false);

        repository.save(newUser);

        EmailTokenEntity tokenEntity = createVerificationToken(newUser);

        try {
            emailService.sendVerificationEmail(newUser.getEmail(), tokenEntity.getToken());
        } catch (Exception ex) {
            System.err.println("Failed to send verification email: " + ex.getMessage());
        }
    }

    @Transactional
    public void verifyEmail(String token) {
        EmailTokenEntity tokenEntity = emailTokenRepository.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid verification token."));

        if (tokenEntity.getUsedAt() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Verification token already used.");
        }
        if (tokenEntity.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Verification token expired.");
        }

        UserEntity user = tokenEntity.getUser();
        user.setEmailVerified(true);
        repository.save(user);

        tokenEntity.setUsedAt(Instant.now());
        emailTokenRepository.save(tokenEntity);
    }

    @Transactional
    public void resendVerificationEmail(String email) {
        UserEntity user = repository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is already verified.");
        }

        EmailTokenEntity tokenEntity = createVerificationToken(user);

        try {
            emailService.sendVerificationEmail(user.getEmail(), tokenEntity.getToken());
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not send verification email.");
        }
    }

    @Transactional
    public void requestEmailChange(Long userId, String newEmail) {
        UserEntity user = repository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));

        String normalizedEmail = newEmail == null ? "" : newEmail.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New email is required.");
        }

        if (normalizedEmail.equalsIgnoreCase(user.getEmail())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New email must be different from current email.");
        }

        if (repository.existsByEmail(normalizedEmail) || repository.existsByPendingEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use.");
        }

        String token = UUID.randomUUID().toString();
        user.setPendingEmail(normalizedEmail);
        user.setEmailChangeToken(token);
        user.setEmailChangeExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
        repository.save(user);

        try {
            emailService.sendEmailChangeVerification(normalizedEmail, token);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not send verification email.");
        }
    }

    @Transactional
    public void confirmEmailChange(String token) {
        UserEntity user = repository.findByEmailChangeToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid email change token."));

        if (user.getPendingEmail() == null || user.getEmailChangeExpiresAt() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No pending email change found.");
        }

        if (user.getEmailChangeExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email change token expired.");
        }

        String pendingEmail = user.getPendingEmail();
        if (repository.existsByEmail(pendingEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use.");
        }

        user.setEmail(pendingEmail);
        user.setPendingEmail(null);
        user.setEmailChangeToken(null);
        user.setEmailChangeExpiresAt(null);
        user.setEmailVerified(true);
        repository.save(user);
    }

    private EmailTokenEntity createVerificationToken(UserEntity user) {
        emailTokenRepository.deleteAllByUser(user);

        EmailTokenEntity tokenEntity = EmailTokenEntity.builder()
                .token(UUID.randomUUID().toString())
                .user(user)
                .expiresAt(Instant.now().plus(24, ChronoUnit.HOURS))
                .usedAt(null)
                .build();

        return emailTokenRepository.save(tokenEntity);
    }
}