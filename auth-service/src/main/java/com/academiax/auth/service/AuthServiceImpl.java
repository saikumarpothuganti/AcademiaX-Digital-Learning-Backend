package com.academiax.auth.service;

import com.academiax.auth.dto.*;
import com.academiax.auth.email.EmailService;
import com.academiax.auth.entity.AuthProvider;
import com.academiax.auth.entity.Role;
import com.academiax.auth.entity.User;
import com.academiax.auth.exception.UserAlreadyExistsException;
import com.academiax.auth.repository.UserRepository;
import com.academiax.auth.security.JwtTokenProvider;
import com.academiax.auth.sso.GoogleSsoProviderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final GoogleSsoProviderService googleSsoProviderService;
    private final EmailService emailService;

    // Short-lived one-time codes for Google OAuth2 callback: code -> AuthResponse
    private final ConcurrentHashMap<String, AuthResponse> pendingOAuthCodes = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            GoogleSsoProviderService googleSsoProviderService) {
        this(userRepository, passwordEncoder, jwtTokenProvider, googleSsoProviderService, null);
    }

    @Autowired
    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            GoogleSsoProviderService googleSsoProviderService,
            EmailService emailService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.googleSsoProviderService = googleSsoProviderService;
        this.emailService = emailService;
    }

    @Override
    public AuthResponse loginUser(LoginRequest loginRequest) {
        // Find user by username or email
        User user = userRepository.findByUsername(loginRequest.getUsername())
                .or(() -> userRepository.findByEmail(loginRequest.getUsername()))
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));

        // Only LOCAL users can login with password
        if (user.getAuthProvider() != AuthProvider.LOCAL) {
            throw new BadCredentialsException("This account uses " + user.getAuthProvider() + " login. Please use the corresponding SSO button.");
        }

        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("Invalid username or password");
        }

        String token = jwtTokenProvider.generateToken(user.getUsername(), user.getRole());
        return new AuthResponse(
                token,
                jwtTokenProvider.getExpirationMs() / 1000,
                user.getUsername(),
                user.getRole()
        );
    }

    @Override
    @Transactional
    public RegisterResponse registerUser(RegisterRequest registerRequest) {
        if (userRepository.existsByUsername(registerRequest.getUsername())) {
            throw new UserAlreadyExistsException("Username '" + registerRequest.getUsername() + "' is already taken");
        }
        if (userRepository.existsByEmail(registerRequest.getEmail())) {
            throw new UserAlreadyExistsException("Email '" + registerRequest.getEmail() + "' is already registered");
        }

        // Public registration always defaults to STUDENT for security.
        // INSTRUCTOR/ADMIN must be assigned by an admin after registration.
        Role assignedRole = Role.STUDENT;

        User user = new User(
                registerRequest.getUsername(),
                registerRequest.getEmail(),
                passwordEncoder.encode(registerRequest.getPassword()),
                assignedRole
        );
        user.setEmailVerified(true); // Local login allowed immediately; verification link still issued
        String verificationToken = UUID.randomUUID().toString();
        user.setVerificationToken(verificationToken);
        user.setVerificationTokenExpiry(LocalDateTime.now().plusHours(24));

        userRepository.save(user);

        if (emailService != null) {
            emailService.sendVerificationEmail(user.getEmail(), verificationToken);
        }

        logger.info("New user registered: username={}, role={}", user.getUsername(), assignedRole);

        return new RegisterResponse(
                "User registered successfully. Please log in.",
                user.getUsername(),
                assignedRole
        );
    }

    @Override
    @Transactional
    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        userRepository.findByEmail(request.getEmail()).ifPresent(user -> {
            if (user.getAuthProvider() == AuthProvider.LOCAL) {
                String resetToken = UUID.randomUUID().toString();
                user.setPasswordResetToken(resetToken);
                user.setPasswordResetTokenExpiry(LocalDateTime.now().plusHours(1));
                userRepository.save(user);
                if (emailService != null) {
                    emailService.sendPasswordResetEmail(user.getEmail(), resetToken);
                }
                logger.info("Password reset token generated for user={}", user.getUsername());
            }
        });
        return new MessageResponse("If an account with that email exists, a password reset link will be sent.");
    }

    @Override
    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByPasswordResetToken(request.getToken())
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired password reset token"));

        if (user.getPasswordResetTokenExpiry() == null
                || user.getPasswordResetTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Invalid or expired password reset token");
        }

        if (user.getAuthProvider() != AuthProvider.LOCAL) {
            throw new IllegalArgumentException("Password reset is only available for local accounts");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordResetToken(null);
        user.setPasswordResetTokenExpiry(null);
        userRepository.save(user);

        logger.info("Password reset completed for user={}", user.getUsername());
        return new MessageResponse("Password reset successfully. Please sign in with your new password.");
    }

    @Override
    @Transactional
    public MessageResponse verifyEmail(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Verification token is required");
        }

        User user = userRepository.findByVerificationToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired verification token"));

        if (user.getVerificationTokenExpiry() != null
                && user.getVerificationTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Verification token has expired");
        }

        user.setEmailVerified(true);
        user.setVerificationToken(null);
        user.setVerificationTokenExpiry(null);
        userRepository.save(user);

        logger.info("Email verified for user={}", user.getUsername());
        return new MessageResponse("Email verified successfully.");
    }

    /**
     * Processes a verified Google SSO user info, finds or creates a local User,
     * generates an AcademiaX JWT, and stores it under a short-lived one-time code.
     * Returns the one-time code for the frontend to exchange.
     */
    @Transactional
    public String processGoogleUser(SsoUserInfo ssoUserInfo) {
        // Try to find existing user by Google provider ID first, then by email
        Optional<User> existingUser = userRepository.findByAuthProviderAndProviderId(
                AuthProvider.GOOGLE, ssoUserInfo.getProviderId());

        if (!existingUser.isPresent()) {
            existingUser = userRepository.findByEmail(ssoUserInfo.getEmail());
        }

        User user;
        if (existingUser.isPresent()) {
            user = existingUser.get();
            // Update provider info if the user previously had a different auth method
            if (user.getAuthProvider() == AuthProvider.LOCAL) {
                logger.info("Linking existing local user '{}' with Google SSO", user.getUsername());
                user.setAuthProvider(AuthProvider.GOOGLE);
                user.setProviderId(ssoUserInfo.getProviderId());
                user.setEmailVerified(true);
                userRepository.save(user);
            }
        } else {
            // Create new user from Google identity — always STUDENT
            String username = generateUniqueUsername(ssoUserInfo.getEmail(), ssoUserInfo.getName());
            user = new User(
                    username,
                    ssoUserInfo.getEmail(),
                    "", // No password for SSO users
                    Role.STUDENT,
                    AuthProvider.GOOGLE,
                    ssoUserInfo.getProviderId()
            );
            if (ssoUserInfo.getPictureUrl() != null) {
                user.setAvatarUrl(ssoUserInfo.getPictureUrl());
            }
            userRepository.save(user);
            logger.info("New Google SSO user created: username={}", username);
        }

        // Generate AcademiaX JWT
        String jwt = jwtTokenProvider.generateToken(user.getUsername(), user.getRole());
        AuthResponse authResponse = new AuthResponse(
                jwt,
                jwtTokenProvider.getExpirationMs() / 1000,
                user.getUsername(),
                user.getRole()
        );

        // Store under one-time code, expire after 5 minutes
        String code = UUID.randomUUID().toString();
        pendingOAuthCodes.put(code, authResponse);
        scheduler.schedule(() -> pendingOAuthCodes.remove(code), 5, TimeUnit.MINUTES);

        return code;
    }

    /**
     * Exchanges a one-time OAuth code for the AcademiaX AuthResponse.
     */
    public AuthResponse exchangeOAuthCode(String code) {
        AuthResponse response = pendingOAuthCodes.remove(code);
        if (response == null) {
            throw new IllegalArgumentException("Invalid or expired OAuth code");
        }
        return response;
    }

    @Override
    public AuthResponse ssoLogin(SsoLoginRequest request, AuthProvider provider) {
        // This endpoint is no longer used — Google SSO uses the redirect flow via AuthController
        throw new UnsupportedOperationException("Use the OAuth2 redirect flow via /oauth2/google/init");
    }

    private String generateUniqueUsername(String email, String name) {
        // Prefer name-based username, fall back to email prefix
        String base = (name != null && !name.isBlank())
                ? name.toLowerCase().replaceAll("[^a-z0-9]", "_").replaceAll("_+", "_").replaceAll("^_|_$", "")
                : email.split("@")[0].toLowerCase().replaceAll("[^a-z0-9]", "_");

        if (base.isEmpty()) base = "user";

        String candidate = base;
        int attempt = 0;
        while (userRepository.existsByUsername(candidate)) {
            attempt++;
            candidate = base + "_" + attempt;
        }
        return candidate;
    }
}
