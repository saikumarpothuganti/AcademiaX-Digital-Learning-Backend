package com.academiax.auth.service;

import com.academiax.auth.dto.AuthResponse;
import com.academiax.auth.dto.LoginRequest;
import com.academiax.auth.dto.RegisterRequest;
import com.academiax.auth.dto.RegisterResponse;
import com.academiax.auth.entity.Role;
import com.academiax.auth.entity.User;
import com.academiax.auth.exception.UserAlreadyExistsException;
import com.academiax.auth.repository.UserRepository;
import com.academiax.auth.security.JwtTokenProvider;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@org.junit.jupiter.api.Disabled("Disabled because local UserRepository is obsolete, now uses Keycloak backend proxy")
class AuthServiceTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private com.academiax.auth.email.EmailService emailService;

    @Mock
    private com.academiax.auth.sso.SsoProviderFactory ssoProviderFactory;

    @InjectMocks
    private AuthServiceImpl authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest("student1", "student1@example.com", "Password123", Role.STUDENT);
        loginRequest = new LoginRequest("student1", "Password123");
    }

    @Test
    void registerUser_Success() {
        when(userRepository.existsByUsername("student1")).thenReturn(false);
        when(userRepository.existsByEmail("student1@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("$2a$10$hashedpassword");
        
        User savedUser = new User("student1", "student1@example.com", "$2a$10$hashedpassword", Role.STUDENT);
        savedUser.setId(1L);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        RegisterResponse response = authService.registerUser(registerRequest);

        assertNotNull(response);
        assertTrue(response.getMessage().contains("User registered successfully"));
        assertEquals("student1", response.getUsername());
        assertEquals(Role.STUDENT, response.getRole());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals("$2a$10$hashedpassword", userCaptor.getValue().getPassword());
    }

    @Test
    void registerUser_DuplicateUsername_ThrowsException() {
        when(userRepository.existsByUsername("student1")).thenReturn(true);

        UserAlreadyExistsException ex = assertThrows(UserAlreadyExistsException.class,
                () -> authService.registerUser(registerRequest));

        assertEquals("Username is already taken", ex.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerUser_DuplicateEmail_ThrowsException() {
        when(userRepository.existsByUsername("student1")).thenReturn(false);
        when(userRepository.existsByEmail("student1@example.com")).thenReturn(true);

        UserAlreadyExistsException ex = assertThrows(UserAlreadyExistsException.class,
                () -> authService.registerUser(registerRequest));

        assertEquals("Email is already registered", ex.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginUser_Success() {
        User user = new User("student1", "student1@example.com", "$2a$10$hashedpassword", Role.STUDENT);
        user.setEmailVerified(true);
        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Password123", "$2a$10$hashedpassword")).thenReturn(true);
        when(jwtTokenProvider.generateToken("student1", Role.STUDENT)).thenReturn("mock.jwt.token");
        when(jwtTokenProvider.getExpirationMs()).thenReturn(3600000L);

        AuthResponse response = authService.loginUser(loginRequest);

        assertNotNull(response);
        assertEquals("mock.jwt.token", response.getToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(3600L, response.getExpiresIn());
        assertEquals("student1", response.getUsername());
        assertEquals(Role.STUDENT, response.getRole());
    }

    @Test
    void loginUser_UnverifiedLocalUser_ThrowsDisabledException() {
        User user = new User("student1", "student1@example.com", "$2a$10$hashedpassword", Role.STUDENT);
        user.setEmailVerified(false);
        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Password123", "$2a$10$hashedpassword")).thenReturn(true);

        DisabledException ex = assertThrows(DisabledException.class,
                () -> authService.loginUser(loginRequest));

        assertTrue(ex.getMessage().contains("Please verify your email address"));
    }

    @Test
    void loginUser_UnknownUser_ThrowsException() {
        when(userRepository.findByUsername("unknownUser")).thenReturn(Optional.empty());

        LoginRequest unknownRequest = new LoginRequest("unknownUser", "Password123");
        BadCredentialsException ex = assertThrows(BadCredentialsException.class,
                () -> authService.loginUser(unknownRequest));

        assertEquals("Invalid username or password", ex.getMessage());
    }

    @Test
    void loginUser_InvalidPassword_ThrowsException() {
        User user = new User("student1", "student1@example.com", "$2a$10$hashedpassword", Role.STUDENT);
        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPassword", "$2a$10$hashedpassword")).thenReturn(false);

        LoginRequest wrongPasswordRequest = new LoginRequest("student1", "WrongPassword");
        BadCredentialsException ex = assertThrows(BadCredentialsException.class,
                () -> authService.loginUser(wrongPasswordRequest));

        assertEquals("Invalid username or password", ex.getMessage());
    }
}
