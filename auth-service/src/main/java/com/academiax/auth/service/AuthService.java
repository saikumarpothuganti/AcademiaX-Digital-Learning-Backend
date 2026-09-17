package com.academiax.auth.service;

import com.academiax.auth.dto.AuthResponse;
import com.academiax.auth.dto.LoginRequest;
import com.academiax.auth.dto.RegisterRequest;
import com.academiax.auth.dto.RegisterResponse;

public interface AuthService {

    RegisterResponse registerUser(RegisterRequest registerRequest);

    AuthResponse loginUser(LoginRequest loginRequest);
}
