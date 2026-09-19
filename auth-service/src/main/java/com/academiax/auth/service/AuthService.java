package com.academiax.auth.service;

import com.academiax.auth.dto.AuthResponse;
import com.academiax.auth.dto.ForgotPasswordRequest;
import com.academiax.auth.dto.LoginRequest;
import com.academiax.auth.dto.MessageResponse;
import com.academiax.auth.dto.RegisterRequest;
import com.academiax.auth.dto.RegisterResponse;
import com.academiax.auth.dto.ResetPasswordRequest;
import com.academiax.auth.dto.SsoLoginRequest;
import com.academiax.auth.entity.AuthProvider;

public interface AuthService {

    RegisterResponse registerUser(RegisterRequest registerRequest);

    AuthResponse loginUser(LoginRequest loginRequest);

    MessageResponse forgotPassword(ForgotPasswordRequest request);

    MessageResponse resetPassword(ResetPasswordRequest request);

    MessageResponse verifyEmail(String token);

    AuthResponse ssoLogin(SsoLoginRequest request, AuthProvider provider);
}
