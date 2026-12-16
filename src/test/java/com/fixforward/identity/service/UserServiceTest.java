
package com.fixforward.identity.service;

import com.fixforward.identity.dto.LoginRequest;
import com.fixforward.identity.dto.NotificationContactResponse;
import com.fixforward.identity.dto.LoginResponse;
import com.fixforward.identity.dto.RegisterRequest;
import com.fixforward.identity.dto.RegisterResponse;
import com.fixforward.identity.entity.Role;
import com.fixforward.identity.entity.User;
import com.fixforward.identity.exception.DuplicateEmailException;
import com.fixforward.identity.exception.InvalidCredentialsException;
import com.fixforward.identity.repository.RoleRepository;
import com.fixforward.identity.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private Role customerRole;

    @BeforeEach
    void setUp() {
        customerRole = new Role("CUSTOMER");
    }

    @Test
    void shouldPromoteExistingAccountToProviderOnlyAfterApproval() {
        User user = new User();
        user.setEmail("provider@example.com");
        user.setRole(customerRole);
        Role providerRole = new Role("PROVIDER");
        when(userRepository.findByEmail("provider@example.com")).thenReturn(Optional.of(user));
        when(roleRepository.findByName("PROVIDER")).thenReturn(Optional.of(providerRole));
        when(userRepository.save(user)).thenReturn(user);

        RegisterResponse response = userService.approveProviderAccount(" provider@example.com ");

        assertEquals("provider@example.com", response.getEmail());
        assertEquals("PROVIDER", response.getRole());
        assertEquals("PROVIDER", user.getRole().getName());
        verify(userRepository).save(user);
    }

    @Test
    void shouldRejectProviderApprovalForUnknownAccount() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> userService.approveProviderAccount("missing@example.com"));
        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectBlankEmailForProviderApproval() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> userService.approveProviderAccount("  "));
        assertEquals(org.springframework.http.HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(userRepository, never()).findByEmail(anyString());
    }

    @Test
    void shouldRegisterCustomerSuccessfully() {

        RegisterRequest request = new RegisterRequest();
        request.setFullName("Rahul Sharma");
        request.setEmail("rahul.test@example.com");
        request.setPassword("RahulTest123");
        request.setPhoneNumber("9876543210");

        // Add these two lines here
        when(passwordEncoder.encode(any(CharSequence.class)))
            .thenReturn("mock-hashed-password");

        when(userRepository.existsByEmail(request.getEmail()))
            .thenReturn(false);

        when(roleRepository.findByName("CUSTOMER"))
            .thenReturn(Optional.of(customerRole));

        when(userRepository.save(any(User.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        RegisterResponse response =
            userService.registerUser(request);

        assertEquals(
            "User registered successfully",
            response.getMessage());

        assertEquals(
            "rahul.test@example.com",
            response.getEmail());

        assertEquals("CUSTOMER", response.getRole());

        verify(passwordEncoder).encode("RahulTest123");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void shouldRejectDuplicateEmail() {

        RegisterRequest request = new RegisterRequest();
        request.setEmail("rahul.test@example.com");

        when(userRepository.existsByEmail(request.getEmail()))
                .thenReturn(true);

        assertThrows(
                DuplicateEmailException.class,
                () -> userService.registerUser(request)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldLoginSuccessfullyAndGenerateJwt() {

        String rawPassword = "RahulTest123";

        User user = new User();
        user.setEmail("rahul.test@example.com");
        user.setPassword("mock-hashed-password");
        user.setRole(customerRole);
        user.setEnabled(true);

        LoginRequest request = new LoginRequest();
        request.setEmail("rahul.test@example.com");
        request.setPassword(rawPassword);

        when(userRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                eq(rawPassword),
                eq("mock-hashed-password")))
                .thenReturn(true);        

        when(jwtService.generateToken(user))
                .thenReturn("mock-jwt-token");

        when(jwtService.getExpirationSeconds())
                .thenReturn(3600L);

        LoginResponse response = userService.loginUser(request);

        assertEquals("Login successful", response.getMessage());
        assertEquals("rahul.test@example.com", response.getEmail());
        assertEquals("CUSTOMER", response.getRole());
        assertEquals("mock-jwt-token", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(3600L, response.getExpiresIn());

        verify(passwordEncoder).matches(
                rawPassword,
                "mock-hashed-password");

        verify(jwtService).generateToken(user);
    }

    @Test
    void shouldRejectIncorrectPassword() {

        User user = new User();
        user.setEmail("rahul.test@example.com");
        user.setPassword("mock-hashed-password");
        user.setRole(customerRole);
        user.setEnabled(true);

        LoginRequest request = new LoginRequest();
        request.setEmail("rahul.test@example.com");
        request.setPassword("WrongPassword123");

        when(userRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                eq("WrongPassword123"),
                eq("mock-hashed-password")))
                .thenReturn(false);        


        assertThrows(
                InvalidCredentialsException.class,
                () -> userService.loginUser(request)
        );

        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void shouldRejectDisabledUser() {

        User user = new User();
        user.setEmail("rahul.test@example.com");
        user.setPassword("mock-hashed-password");
        user.setRole(customerRole);
        user.setEnabled(false);

        LoginRequest request = new LoginRequest();
        request.setEmail("rahul.test@example.com");
        request.setPassword("RahulTest123");

        when(userRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.of(user));

        assertThrows(
                InvalidCredentialsException.class,
                () -> userService.loginUser(request)
        );

        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void shouldReturnOnlyEnabledUsersNotificationContact() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setEmail("customer@example.com");
        user.setEnabled(true);
        ReflectionTestUtils.setField(user, "id", userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        NotificationContactResponse response = userService.getNotificationContact(userId);

        assertEquals(userId, response.userId());
        assertEquals("customer@example.com", response.email());
        verify(userRepository).findById(userId);
    }

    @Test
    void shouldNotExposeNotificationContactForDisabledUsers() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setEmail("disabled@example.com");
        user.setEnabled(false);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.getNotificationContact(userId));

        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(userRepository).findById(userId);
    }

    @Test
    void shouldReturnNotFoundWhenNotificationContactUserDoesNotExist() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.getNotificationContact(userId));

        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(userRepository).findById(userId);
    }

}
