package com.academiax.auth.controller;

import com.academiax.auth.dto.AuthResponse;
import com.academiax.auth.dto.LoginRequest;
import com.academiax.auth.dto.RegisterRequest;
import com.academiax.auth.dto.RegisterResponse;
import com.academiax.auth.dto.SsoUserInfo;
import com.academiax.auth.entity.AuthProvider;
import com.academiax.auth.entity.Role;
import com.academiax.auth.service.AuthService;
import com.academiax.auth.service.AuthServiceImpl;
import com.academiax.auth.sso.GoogleSsoProviderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AuthControllerTests {

    @Mock
    private AuthService authService;

    @Mock
    private AuthServiceImpl authServiceImpl;

    @Mock
    private GoogleSsoProviderService googleSsoProviderService;

    private AuthController authController;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        authController = new AuthController(authService, authServiceImpl, googleSsoProviderService);
    }

    @Test
    void testRegister() {
        RegisterRequest req = new RegisterRequest("testuser", "test@test.com", "pass", Role.STUDENT);
        RegisterResponse res = new RegisterResponse("User registered successfully. Please log in.", "testuser", Role.STUDENT);

        when(authService.registerUser(any(RegisterRequest.class))).thenReturn(res);

        ResponseEntity<RegisterResponse> responseEntity = authController.register(req);

        assertEquals(HttpStatus.CREATED, responseEntity.getStatusCode());
        assertNotNull(responseEntity.getBody());
        assertEquals("testuser", responseEntity.getBody().getUsername());
    }

    @Test
    void testLogin() {
        LoginRequest req = new LoginRequest();
        req.setUsername("testuser");
        req.setPassword("pass");

        AuthResponse res = new AuthResponse("token123", 3600, "testuser", Role.STUDENT);

        when(authService.loginUser(any(LoginRequest.class))).thenReturn(res);

        ResponseEntity<AuthResponse> responseEntity = authController.login(req);

        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertNotNull(responseEntity.getBody());
        assertEquals("token123", responseEntity.getBody().getToken());
    }

    @Test
    void testGoogleOAuthInit_RedirectsWithEncodedScope() {
        ReflectionTestUtils.setField(authController, "googleClientId", "test-client-id");
        ReflectionTestUtils.setField(authController, "googleRedirectUri", "http://localhost:8081/oauth2/google/callback");

        ResponseEntity<Void> response = authController.googleOAuthInit();

        assertEquals(HttpStatus.FOUND, response.getStatusCode());
        assertNotNull(response.getHeaders().getLocation());
        String location = response.getHeaders().getLocation().toString();
        assertTrue(location.contains("client_id=test-client-id"));
        assertTrue(location.contains("scope=openid%20email%20profile"));
    }

    @Test
    void testGoogleOAuthInit_MissingClientId_Returns503() {
        ReflectionTestUtils.setField(authController, "googleClientId", "");

        ResponseEntity<Void> response = authController.googleOAuthInit();

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
    }

    @Test
    void testGoogleOAuthCallback_SuccessRedirectsWithOneTimeCode() {
        ReflectionTestUtils.setField(authController, "googleRedirectUri", "http://localhost:8081/oauth2/google/callback");
        ReflectionTestUtils.setField(authController, "frontendUrl", "http://localhost:5173");

        SsoUserInfo userInfo = new SsoUserInfo("sub-123", "student@gmail.com", "Student User", null, AuthProvider.GOOGLE);
        when(googleSsoProviderService.exchangeCodeForUserInfo("google-code", "http://localhost:8081/oauth2/google/callback"))
                .thenReturn(userInfo);
        when(authServiceImpl.processGoogleUser(userInfo)).thenReturn("one-time-uuid");

        ResponseEntity<Void> response = authController.googleOAuthCallback("google-code", null);

        assertEquals(HttpStatus.FOUND, response.getStatusCode());
        assertNotNull(response.getHeaders().getLocation());
        assertEquals("http://localhost:5173/auth/callback?code=one-time-uuid", response.getHeaders().getLocation().toString());
    }

    @Test
    void testGoogleOAuthCallback_ErrorRedirectsToSignIn() {
        ReflectionTestUtils.setField(authController, "frontendUrl", "http://localhost:5173");

        ResponseEntity<Void> response = authController.googleOAuthCallback(null, "access_denied");

        assertEquals(HttpStatus.FOUND, response.getStatusCode());
        assertNotNull(response.getHeaders().getLocation());
        assertEquals("http://localhost:5173/signin?error=google_auth_failed", response.getHeaders().getLocation().toString());
    }

    @Test
    void testExchangeGoogleCode_ValidCodeReturns200_InvalidReturns401() {
        AuthResponse res = new AuthResponse("jwt-token", 3600, "sai_kumar", Role.STUDENT);
        when(authServiceImpl.exchangeOAuthCode("valid-code")).thenReturn(res);
        when(authServiceImpl.exchangeOAuthCode("used-code")).thenThrow(new IllegalArgumentException("Invalid or expired OAuth code"));

        ResponseEntity<AuthResponse> okResponse = authController.exchangeGoogleCode("valid-code");
        assertEquals(HttpStatus.OK, okResponse.getStatusCode());
        assertNotNull(okResponse.getBody());
        assertEquals("jwt-token", okResponse.getBody().getToken());
        assertEquals("sai_kumar", okResponse.getBody().getUsername());

        ResponseEntity<AuthResponse> unauthorizedResponse = authController.exchangeGoogleCode("used-code");
        assertEquals(HttpStatus.UNAUTHORIZED, unauthorizedResponse.getStatusCode());
    }
}
