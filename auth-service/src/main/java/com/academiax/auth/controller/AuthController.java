package com.academiax.auth.controller;

import com.academiax.auth.dto.AuthResponse;
import com.academiax.auth.dto.ForgotPasswordRequest;
import com.academiax.auth.dto.LoginRequest;
import com.academiax.auth.dto.MessageResponse;
import com.academiax.auth.dto.RegisterRequest;
import com.academiax.auth.dto.RegisterResponse;
import com.academiax.auth.dto.ResetPasswordRequest;
import com.academiax.auth.dto.SsoUserInfo;
import com.academiax.auth.entity.AuthProvider;
import com.academiax.auth.service.AuthService;
import com.academiax.auth.service.AuthServiceImpl;
import com.academiax.auth.sso.GoogleSsoProviderService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final AuthServiceImpl authServiceImpl;
    private final GoogleSsoProviderService googleSsoProviderService;

    @Value("${app.google.client-id:}")
    private String googleClientId;

    @Value("${app.google.redirect-uri:http://localhost:8081/oauth2/google/callback}")
    private String googleRedirectUri;

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    public AuthController(AuthService authService,
                          AuthServiceImpl authServiceImpl,
                          GoogleSsoProviderService googleSsoProviderService) {
        this.authService = authService;
        this.authServiceImpl = authServiceImpl;
        this.googleSsoProviderService = googleSsoProviderService;
    }

    // ===== Normal Login / Register =====

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest registerRequest) {
        RegisterResponse response = authService.registerUser(registerRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        AuthResponse response = authService.loginUser(loginRequest);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<MessageResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        MessageResponse response = authService.forgotPassword(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<MessageResponse> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        MessageResponse response = authService.resetPassword(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/verify-email")
    public ResponseEntity<MessageResponse> verifyEmail(@RequestParam("token") String token) {
        MessageResponse response = authService.verifyEmail(token);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<MessageResponse> logout() {
        return ResponseEntity.ok(new MessageResponse("Logged out successfully"));
    }

    // ===== Google OAuth2 Redirect Flow =====

    /**
     * Step 1: Redirect the browser to Google's OAuth2 consent page.
     * Frontend calls: GET /api/auth/oauth2/google/init
     * Auth Service responds with 302 redirect to Google.
     */
    @GetMapping("/oauth2/google/init")
    public ResponseEntity<Void> googleOAuthInit() {
        if (googleClientId == null || googleClientId.isBlank()) {
            logger.error("GOOGLE_CLIENT_ID is not configured");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }

        String googleAuthUrl = UriComponentsBuilder
                .fromUriString("https://accounts.google.com/o/oauth2/v2/auth")
                .queryParam("client_id", googleClientId)
                .queryParam("redirect_uri", googleRedirectUri)
                .queryParam("response_type", "code")
                .queryParam("scope", "openid email profile")
                .queryParam("access_type", "online")
                .encode()
                .build()
                .toUriString();

        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(googleAuthUrl))
                .build();
    }

    /**
     * Step 2: Google redirects back here with an authorization code.
     * Auth Service exchanges the code for an ID token, verifies it,
     * finds/creates the AcademiaX user, and redirects frontend to /auth/callback?code=ONE_TIME_CODE
     */
    @GetMapping("/oauth2/google/callback")
    public ResponseEntity<Void> googleOAuthCallback(
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "error", required = false) String error) {

        if (error != null || code == null) {
            logger.warn("Google OAuth callback received error or missing code: {}", error);
            String redirectUrl = frontendUrl + "/signin?error=google_auth_failed";
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(redirectUrl))
                    .build();
        }

        try {
            // Exchange authorization code for ID token using Google's token endpoint
            SsoUserInfo ssoUserInfo = googleSsoProviderService.exchangeCodeForUserInfo(code, googleRedirectUri);

            // Process the Google user: find/create AcademiaX user, generate JWT, get one-time code
            String oauthCode = authServiceImpl.processGoogleUser(ssoUserInfo);

            // Redirect frontend to the callback page with the one-time code
            String redirectUrl = frontendUrl + "/auth/callback?code=" + oauthCode;
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(redirectUrl))
                    .build();

        } catch (Exception e) {
            logger.error("Google OAuth2 callback processing failed: {}", e.getMessage());
            String redirectUrl = frontendUrl + "/signin?error=google_auth_failed";
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(redirectUrl))
                    .build();
        }
    }

    /**
     * Step 3: Frontend exchanges the one-time code for the AcademiaX JWT.
     * POST /api/auth/oauth2/google/token?code=ONE_TIME_CODE
     */
    @PostMapping("/oauth2/google/token")
    public ResponseEntity<AuthResponse> exchangeGoogleCode(@RequestParam("code") String code) {
        try {
            AuthResponse response = authServiceImpl.exchangeOAuthCode(code);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }
}
