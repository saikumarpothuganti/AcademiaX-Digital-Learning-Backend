package com.academiax.auth.service;

import com.academiax.auth.dto.*;
import com.academiax.auth.entity.AuthProvider;
import com.academiax.auth.entity.Role;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.Base64;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class AuthServiceImpl implements AuthService {

    private final String keycloakIssuerUri;

    private final String clientId = "academiax-frontend";
    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AuthServiceImpl(@Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri:http://localhost:8085/realms/academiax}") String keycloakIssuerUri) {
        this.keycloakIssuerUri = keycloakIssuerUri;
    }

    @Override
    public AuthResponse loginUser(LoginRequest loginRequest) {
        try {
            String tokenUrl = keycloakIssuerUri + "/protocol/openid-connect/token";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("client_id", clientId);
            body.add("grant_type", "password");
            body.add("username", loginRequest.getUsername());
            body.add("password", loginRequest.getPassword());

            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(tokenUrl, request, Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> responseBody = response.getBody();
                String accessToken = (String) responseBody.get("access_token");
                Integer expiresIn = (Integer) responseBody.get("expires_in");
                
                // Parse JWT to extract roles and username
                String[] chunks = accessToken.split("\\.");
                String payload = new String(Base64.getUrlDecoder().decode(chunks[1]));
                Map<String, Object> claims = objectMapper.readValue(payload, Map.class);
                
                String preferredUsername = (String) claims.get("preferred_username");
                Map<String, Object> realmAccess = (Map<String, Object>) claims.get("realm_access");
                List<String> roles = (List<String>) realmAccess.get("roles");
                
                Role highestRole = Role.STUDENT;
                if (roles.contains("ADMIN")) highestRole = Role.ADMIN;
                else if (roles.contains("INSTRUCTOR")) highestRole = Role.INSTRUCTOR;
                
                return new AuthResponse(
                        accessToken,
                        expiresIn != null ? expiresIn : 3600,
                        preferredUsername,
                        highestRole
                );
            }
            throw new BadCredentialsException("Invalid username or password");
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.BadRequest e) {
            throw new BadCredentialsException("Invalid username or password");
        } catch (Exception e) {
            throw new RuntimeException("Authentication failed", e);
        }
    }

    @Override
    public RegisterResponse registerUser(RegisterRequest registerRequest) {
        // First get admin token to create user
        try {
            String adminTokenUrl = keycloakIssuerUri + "/protocol/openid-connect/token";
            
            HttpHeaders tokenHeaders = new HttpHeaders();
            tokenHeaders.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            MultiValueMap<String, String> tokenBody = new LinkedMultiValueMap<>();
            tokenBody.add("client_id", "academiax-backend");
            tokenBody.add("grant_type", "client_credentials");
            tokenBody.add("client_secret", System.getenv().getOrDefault("KEYCLOAK_BACKEND_SECRET", "backend-secret"));
            
            ResponseEntity<Map> tokenResponse = restTemplate.postForEntity(adminTokenUrl, new HttpEntity<>(tokenBody, tokenHeaders), Map.class);
            String adminToken = (String) tokenResponse.getBody().get("access_token");
            
            // Create User
            String usersUrl = keycloakIssuerUri + "/users";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(adminToken);
            
            Map<String, Object> credential = Map.of(
                "type", "password",
                "value", registerRequest.getPassword(),
                "temporary", false
            );
            
            Map<String, Object> userBody = Map.of(
                "username", registerRequest.getUsername(),
                "email", registerRequest.getEmail(),
                "enabled", true,
                "credentials", List.of(credential),
                "realmRoles", List.of("STUDENT")
            );
            
            restTemplate.postForEntity(usersUrl, new HttpEntity<>(userBody, headers), String.class);
            
            return new RegisterResponse(
                    "User registered successfully. Please log in.",
                    registerRequest.getUsername(),
                    Role.STUDENT
            );
        } catch (Exception e) {
            throw new RuntimeException("Registration failed: " + e.getMessage(), e);
        }
    }

    @Override
    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        return new MessageResponse("Password reset is currently unavailable.");
    }

    @Override
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        return new MessageResponse("Password reset is currently unavailable.");
    }

    @Override
    public MessageResponse verifyEmail(String token) {
        return new MessageResponse("Email verification handled by Keycloak.");
    }

    @Override
    public AuthResponse ssoLogin(SsoLoginRequest request, AuthProvider provider) {
        // The frontend will handle SSO directly using Keycloak redirect
        throw new UnsupportedOperationException("SSO login should be handled by Keycloak redirect");
    }
}
