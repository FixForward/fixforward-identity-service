package com.fixforward.identity.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.fixforward.identity.dto.LoginRequest;
import com.fixforward.identity.dto.NotificationContactResponse;
import java.util.UUID;
import com.fixforward.identity.dto.LoginResponse;
import com.fixforward.identity.dto.RegisterRequest;
import com.fixforward.identity.dto.RegisterResponse;
import com.fixforward.identity.entity.Role;
import com.fixforward.identity.entity.User;
import com.fixforward.identity.exception.DuplicateEmailException;
import com.fixforward.identity.exception.InvalidCredentialsException;
import com.fixforward.identity.repository.RoleRepository;
import com.fixforward.identity.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(
        UserRepository userRepository,
        RoleRepository roleRepository,
        JwtService jwtService,
        PasswordEncoder passwordEncoder) {

    this.userRepository = userRepository;
    this.roleRepository = roleRepository;
    this.jwtService = jwtService;
    this.passwordEncoder = passwordEncoder;
}

    public NotificationContactResponse getNotificationContact(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "USER_NOT_FOUND"));
        if (!user.isEnabled()) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND, "USER_NOT_FOUND");
        }
        return new NotificationContactResponse(user.getId(), user.getEmail());
    }

    public RegisterResponse registerUser(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException(
                    "Email is already registered");
        }

        Role customerRole = roleRepository.findByName("CUSTOMER")
                .orElseThrow(() ->
                        new IllegalStateException(
                                "CUSTOMER role not found"));

        User user = new User();

        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setPassword(
                passwordEncoder.encode(request.getPassword()));
        user.setPhoneNumber(request.getPhoneNumber());
        user.setRole(customerRole);

        userRepository.save(user);

        return new RegisterResponse(
                "User registered successfully",
                user.getEmail(),
                customerRole.getName()
        );
    }

    @org.springframework.transaction.annotation.Transactional
    public RegisterResponse approveProviderAccount(String email) {
        String normalizedEmail = email == null ? "" : email.trim();
        if (normalizedEmail.isBlank()) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Email is required");
        }
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "User account not found"));
        Role providerRole = roleRepository.findByName("PROVIDER")
                .orElseThrow(() -> new IllegalStateException("PROVIDER role not found"));
        user.setRole(providerRole);
        userRepository.save(user);
        return new RegisterResponse(
                "Provider account approved. The user must log in again to receive provider permissions.",
                user.getEmail(),
                providerRole.getName());
    }

    public LoginResponse loginUser(LoginRequest request) {

    User user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() ->
                    new InvalidCredentialsException(
                            "Invalid email or password"));

    if (!passwordEncoder.matches(
            request.getPassword(), user.getPassword())) {
        throw new InvalidCredentialsException(
                "Invalid email or password");
    }

    if (!user.isEnabled()) {
        throw new InvalidCredentialsException(
                "Invalid email or password");
    }

    String accessToken = jwtService.generateToken(user);

            return new LoginResponse(
                "Login successful",
                user.getEmail(),
                user.getRole().getName(),
                accessToken,
                jwtService.getExpirationSeconds()
        );
    }
}