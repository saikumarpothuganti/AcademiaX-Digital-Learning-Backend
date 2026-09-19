package com.academiax.auth.service;

import com.academiax.auth.dto.AuthResponse;
import com.academiax.auth.dto.ForgotPasswordRequest;
import com.academiax.auth.dto.LoginRequest;
import com.academiax.auth.dto.MessageResponse;
import com.academiax.auth.dto.RegisterRequest;
import com.academiax.auth.dto.RegisterResponse;
import com.academiax.auth.dto.ResetPasswordRequest;
import com.academiax.auth.dto.SsoLoginRequest;
import com.academiax.auth.dto.SsoUserInfo;
import com.academiax.auth.email.EmailService;
import com.academiax.auth.entity.AuthProvider;
import com.academiax.auth.entity.Role;
import com.academiax.auth.entity.User;
import com.academiax.auth.exception.UserAlreadyExistsException;
import com.academiax.auth.repository.UserRepository;
import com.academiax.auth.security.JwtTokenProvider;
import com.academiax.auth.sso.SsoProviderFactory;
import com.academiax.auth.sso.SsoProviderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final EmailService emailService;
    private final SsoProviderFactory ssoProviderFactory;

    @Autowired
    public AuthServiceImpl(UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           JwtTokenProvider jwtTokenProvider,
                           EmailService emailService,
                           SsoProviderFactory ssoProviderFactory) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.emailService = emailService;
        this.ssoProviderFactory = ssoProviderFactory;
    }

    @Override
    @Transactional
    public RegisterResponse registerUser(RegisterRequest registerRequest) {
        if (userRepository.existsByUsername(registerRequest.getUsername())) {
            throw new UserAlreadyExistsException("Username is already taken");
        }

        if (userRepository.existsByEmail(registerRequest.getEmail())) {
            throw new UserAlreadyExistsException("Email is already registered");
        }

        String encodedPassword = passwordEncoder.encode(registerRequest.getPassword());

        User user = new User(
                registerRequest.getUsername(),
                registerRequest.getEmail(),
                encodedPassword,
                registerRequest.getRole()
        );

        String verifyToken = UUID.randomUUID().toString();
        user.setVerificationToken(verifyToken);
        user.setVerificationTokenExpiry(LocalDateTime.now().plusHours(24));

        User savedUser = userRepository.save(user);

        try {
            emailService.sendVerificationEmail(savedUser.getEmail(), verifyToken);
        } catch (Exception ignored) {
        }

        return new RegisterResponse(
                "User registered successfully. Please check your email to verify your account.",
                savedUser.getUsername(),
                savedUser.getRole()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse loginUser(LoginRequest loginRequest) {
        User user = userRepository.findByUsername(loginRequest.getUsername())
                .or(() -> userRepository.findByEmail(loginRequest.getUsername()))
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));

        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("Invalid username or password");
        }

        if (user.getAuthProvider() == AuthProvider.LOCAL && !user.isEmailVerified()) {
            throw new org.springframework.security.authentication.DisabledException("Please verify your email address before logging in.");
        }

        String token = jwtTokenProvider.generateToken(user.getUsername(), user.getRole());
        long expiresInSeconds = jwtTokenProvider.getExpirationMs() / 1000;

        return new AuthResponse(
                token,
                expiresInSeconds,
                user.getUsername(),
                user.getRole()
        );
    }

    @Override
    @Transactional
    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElse(null);

        if (user != null) {
            String resetToken = UUID.randomUUID().toString();
            user.setPasswordResetToken(resetToken);
            user.setPasswordResetTokenExpiry(LocalDateTime.now().plusHours(1));
            userRepository.save(user);

            try {
                emailService.sendPasswordResetEmail(user.getEmail(), resetToken);
            } catch (Exception ignored) {
            }
        }

        // Always return success message to prevent user enumeration attacks
        return new MessageResponse("If the email exists in our system, a password reset link has been sent.");
    }

    @Override
    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByPasswordResetToken(request.getToken())
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired password reset token"));

        if (user.getPasswordResetTokenExpiry() != null && user.getPasswordResetTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Password reset token has expired");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordResetToken(null);
        user.setPasswordResetTokenExpiry(null);
        userRepository.save(user);

        return new MessageResponse("Password has been reset successfully. You can now log in with your new password.");
    }

    @Override
    @Transactional
    public MessageResponse verifyEmail(String token) {
        User user = userRepository.findByVerificationToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired email verification token"));

        if (user.getVerificationTokenExpiry() != null && user.getVerificationTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Verification token has expired");
        }

        user.setEmailVerified(true);
        user.setVerificationToken(null);
        user.setVerificationTokenExpiry(null);
        userRepository.save(user);

        return new MessageResponse("Email verified successfully! Your account is active.");
    }

    @Override
    @Transactional
    public AuthResponse ssoLogin(SsoLoginRequest request, AuthProvider provider) {
        SsoProviderService ssoService = ssoProviderFactory.getService(provider);
        SsoUserInfo ssoUser = ssoService.verifyAndExtractUser(request.getIdToken());

        User user = userRepository.findByAuthProviderAndProviderId(provider, ssoUser.getProviderId())
                .or(() -> userRepository.findByEmail(ssoUser.getEmail()))
                .orElseGet(() -> {
                    String baseUsername = ssoUser.getEmail().split("@")[0].replaceAll("[^a-zA-Z0-9_]", "_");
                    String username = baseUsername;
                    int count = 1;
                    while (userRepository.existsByUsername(username)) {
                        username = baseUsername + "_" + count++;
                    }

                    Role role = request.getRole() != null ? request.getRole() : Role.STUDENT;
                    String dummyPassword = passwordEncoder.encode(UUID.randomUUID().toString());

                    User newUser = new User(username, ssoUser.getEmail(), dummyPassword, role, provider, ssoUser.getProviderId());
                    newUser.setAvatarUrl(ssoUser.getPictureUrl());
                    return userRepository.save(newUser);
                });

        if (user.getAuthProvider() == AuthProvider.LOCAL) {
            user.setAuthProvider(provider);
            user.setProviderId(ssoUser.getProviderId());
            if (ssoUser.getPictureUrl() != null) {
                user.setAvatarUrl(ssoUser.getPictureUrl());
            }
            user.setEmailVerified(true);
            userRepository.save(user);
        }

        String jwt = jwtTokenProvider.generateToken(user.getUsername(), user.getRole());
        long expiresInSeconds = jwtTokenProvider.getExpirationMs() / 1000;

        return new AuthResponse(
                jwt,
                expiresInSeconds,
                user.getUsername(),
                user.getRole()
        );
    }
}
