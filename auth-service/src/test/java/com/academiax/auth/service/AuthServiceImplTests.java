package com.academiax.auth.service;

import com.academiax.auth.dto.*;
import com.academiax.auth.email.EmailService;
import com.academiax.auth.entity.AuthProvider;
import com.academiax.auth.entity.Role;
import com.academiax.auth.entity.User;
import com.academiax.auth.repository.UserRepository;
import com.academiax.auth.security.JwtTokenProvider;
import com.academiax.auth.sso.GoogleSsoProviderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceImplTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private GoogleSsoProviderService googleSsoProviderService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private AuthServiceImpl authService;

    private User localUser;

    @BeforeEach
    void setUp() {
        localUser = new User("testuser", "test@test.com", "encodedPassword", Role.STUDENT);
        localUser.setAuthProvider(AuthProvider.LOCAL);
    }

    @Test
    void testLogin_Success() {
        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("password");

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(localUser));
        when(passwordEncoder.matches("password", "encodedPassword")).thenReturn(true);
        when(jwtTokenProvider.generateToken("testuser", Role.STUDENT)).thenReturn("fake-jwt-token");
        when(jwtTokenProvider.getExpirationMs()).thenReturn(3600000L);

        AuthResponse response = authService.loginUser(request);

        assertNotNull(response);
        assertEquals("fake-jwt-token", response.getToken());
        assertEquals("testuser", response.getUsername());
        assertEquals(Role.STUDENT, response.getRole());
    }

    @Test
    void testLogin_InvalidPassword() {
        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("wrongpassword");

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(localUser));
        when(passwordEncoder.matches("wrongpassword", "encodedPassword")).thenReturn(false);

        assertThrows(BadCredentialsException.class, () -> authService.loginUser(request));
    }

    @Test
    void testRegister_Success() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("newuser");
        request.setEmail("new@test.com");
        request.setPassword("password");
        request.setRole(Role.STUDENT);

        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("new@test.com")).thenReturn(false);
        when(passwordEncoder.encode("password")).thenReturn("encodedPassword");
        
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegisterResponse response = authService.registerUser(request);

        assertNotNull(response);
        assertEquals("newuser", response.getUsername());
        assertEquals(Role.STUDENT, response.getRole()); // Assigned as STUDENT by default in logic
        
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void testRegister_PrivilegeEscalationBlocked_ForcesStudent() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("wannabe_admin");
        request.setEmail("wannabe@test.com");
        request.setPassword("password");
        request.setRole(Role.ADMIN);

        when(userRepository.existsByUsername("wannabe_admin")).thenReturn(false);
        when(userRepository.existsByEmail("wannabe@test.com")).thenReturn(false);
        when(passwordEncoder.encode("password")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegisterResponse response = authService.registerUser(request);

        assertEquals(Role.STUDENT, response.getRole());
    }

    @Test
    void testForgotAndResetPassword_Success() {
        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(localUser));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MessageResponse forgotResp = authService.forgotPassword(new ForgotPasswordRequest("test@test.com"));
        assertNotNull(forgotResp.getMessage());
        assertNotNull(localUser.getPasswordResetToken());
        verify(emailService, times(1)).sendPasswordResetEmail(eq("test@test.com"), eq(localUser.getPasswordResetToken()));

        String resetToken = localUser.getPasswordResetToken();
        when(userRepository.findByPasswordResetToken(resetToken)).thenReturn(Optional.of(localUser));
        when(passwordEncoder.encode("newPass123")).thenReturn("newEncodedPassword");

        MessageResponse resetResp = authService.resetPassword(new ResetPasswordRequest(resetToken, "newPass123"));
        assertTrue(resetResp.getMessage().contains("Password reset successfully"));
        assertEquals("newEncodedPassword", localUser.getPassword());
        assertNull(localUser.getPasswordResetToken());
    }

    @Test
    void testResetPassword_ExpiredToken_Throws() {
        localUser.setPasswordResetToken("expired-token");
        localUser.setPasswordResetTokenExpiry(LocalDateTime.now().minusMinutes(5));
        when(userRepository.findByPasswordResetToken("expired-token")).thenReturn(Optional.of(localUser));

        assertThrows(IllegalArgumentException.class, () ->
                authService.resetPassword(new ResetPasswordRequest("expired-token", "newPass123")));
    }

    @Test
    void testProcessGoogleUser_AndExchangeOAuthCode_SingleUse() {
        User googleUser = new User("sai_kumar", "xyz@gmail.com", "unused", Role.STUDENT);
        googleUser.setAuthProvider(AuthProvider.GOOGLE);
        googleUser.setProviderId("google-sub-1");

        SsoUserInfo ssoUserInfo = new SsoUserInfo("google-sub-1", "xyz@gmail.com", "Sai Kumar", "https://pic", AuthProvider.GOOGLE);
        when(userRepository.findByAuthProviderAndProviderId(AuthProvider.GOOGLE, "google-sub-1"))
                .thenReturn(Optional.of(googleUser));
        when(jwtTokenProvider.generateToken("sai_kumar", Role.STUDENT)).thenReturn("google-jwt-token");
        when(jwtTokenProvider.getExpirationMs()).thenReturn(3600000L);

        String oneTimeCode = authService.processGoogleUser(ssoUserInfo);
        assertNotNull(oneTimeCode);

        AuthResponse firstExchange = authService.exchangeOAuthCode(oneTimeCode);
        assertEquals("google-jwt-token", firstExchange.getToken());
        assertEquals("sai_kumar", firstExchange.getUsername());
        assertEquals(Role.STUDENT, firstExchange.getRole());

        assertThrows(IllegalArgumentException.class, () -> authService.exchangeOAuthCode(oneTimeCode));
    }
}
