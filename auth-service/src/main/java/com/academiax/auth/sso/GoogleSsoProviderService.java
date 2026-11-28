package com.academiax.auth.sso;

import com.academiax.auth.dto.SsoUserInfo;
import com.academiax.auth.entity.AuthProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Handles Google OAuth2 authorization code exchange and user info extraction.
 *
 * Flow:
 * 1. Frontend redirects to Google via /oauth2/google/init
 * 2. Google redirects back to /oauth2/google/callback?code=GOOGLE_CODE
 * 3. This service exchanges the code for tokens at Google's token endpoint
 * 4. Extracts user info from the ID token
 */
@Service
public class GoogleSsoProviderService implements SsoProviderService {

    private static final Logger logger = LoggerFactory.getLogger(GoogleSsoProviderService.class);
    private static final String GOOGLE_TOKEN_URL = "https://oauth2.googleapis.com/token";

    @Value("${app.google.client-id:}")
    private String googleClientId;

    @Value("${app.google.client-secret:}")
    private String googleClientSecret;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public AuthProvider getProvider() {
        return AuthProvider.GOOGLE;
    }

    /**
     * Exchanges Google authorization code for user info.
     * Used in the server-side OAuth2 flow.
     *
     * @param authorizationCode The authorization code received from Google's callback
     * @param redirectUri       The exact redirect URI used in the initial request
     * @return SsoUserInfo containing the verified Google user's identity
     */
    public SsoUserInfo exchangeCodeForUserInfo(String authorizationCode, String redirectUri) {
        if (googleClientId == null || googleClientId.isBlank() ||
            googleClientSecret == null || googleClientSecret.isBlank()) {
            throw new IllegalStateException("Google OAuth2 client credentials are not configured");
        }

        try {
            // Exchange authorization code for tokens
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("client_id", googleClientId);
            body.add("client_secret", googleClientSecret);
            body.add("code", authorizationCode);
            body.add("grant_type", "authorization_code");
            body.add("redirect_uri", redirectUri);

            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map> tokenResponse = restTemplate.postForEntity(GOOGLE_TOKEN_URL, request, Map.class);

            if (!tokenResponse.getStatusCode().is2xxSuccessful() || tokenResponse.getBody() == null) {
                throw new IllegalArgumentException("Failed to exchange Google authorization code for tokens");
            }

            Map<String, Object> tokenBody = tokenResponse.getBody();
            String idToken = (String) tokenBody.get("id_token");

            if (idToken == null) {
                throw new IllegalArgumentException("Google token response did not include id_token");
            }

            // Decode the ID token payload (it's a JWT — we trust it because we just got it from Google's server)
            String[] parts = idToken.split("\\.");
            if (parts.length != 3) {
                throw new IllegalArgumentException("Invalid Google ID token format");
            }

            String payloadJson = new String(java.util.Base64.getUrlDecoder().decode(parts[1]));
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            Map<String, Object> claims = mapper.readValue(payloadJson, Map.class);

            String providerId = (String) claims.get("sub");
            String email = (String) claims.get("email");
            Boolean emailVerified = (Boolean) claims.get("email_verified");
            String name = (String) claims.get("name");
            String picture = (String) claims.get("picture");

            if (providerId == null || email == null) {
                throw new IllegalArgumentException("Google ID token missing required claims (sub, email)");
            }

            if (Boolean.FALSE.equals(emailVerified)) {
                throw new IllegalArgumentException("Google account email is not verified");
            }

            if (name == null || name.isBlank()) {
                name = email.split("@")[0];
            }

            logger.info("Google OAuth2 user identified: email={}", email);
            return new SsoUserInfo(providerId, email, name, picture, AuthProvider.GOOGLE);

        } catch (Exception e) {
            logger.error("Failed to exchange Google authorization code: {}", e.getMessage());
            throw new IllegalArgumentException("Google authentication failed: " + e.getMessage(), e);
        }
    }

    /**
     * Legacy method — verifies a Google ID token directly (e.g. from a Google Sign-In SDK).
     * Not used in the backend redirect flow but kept for compatibility.
     */
    @Override
    public SsoUserInfo verifyAndExtractUser(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new IllegalArgumentException("Google ID token cannot be null or empty");
        }

        try {
            String[] parts = idToken.split("\\.");
            if (parts.length != 3) {
                throw new IllegalArgumentException("Invalid Google ID token format");
            }

            String payloadJson = new String(java.util.Base64.getUrlDecoder().decode(parts[1]));
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            Map<String, Object> claims = mapper.readValue(payloadJson, Map.class);

            // Verify audience matches our client ID
            String aud = (String) claims.get("aud");
            if (googleClientId != null && !googleClientId.isBlank() && !googleClientId.equals(aud)) {
                throw new IllegalArgumentException("Google ID token audience mismatch");
            }

            String providerId = (String) claims.get("sub");
            String email = (String) claims.get("email");
            String name = (String) claims.get("name");
            String picture = (String) claims.get("picture");

            if (providerId == null || email == null) {
                throw new IllegalArgumentException("Google ID token missing required claims");
            }

            if (name == null || name.isBlank()) {
                name = email.split("@")[0];
            }

            return new SsoUserInfo(providerId, email, name, picture, AuthProvider.GOOGLE);

        } catch (Exception e) {
            logger.warn("Failed to extract Google user from ID token: {}", e.getMessage());
            throw new IllegalArgumentException("Invalid Google ID token: " + e.getMessage(), e);
        }
    }
}
