package com.academiax.auth.sso;

import com.academiax.auth.dto.SsoUserInfo;
import com.academiax.auth.entity.AuthProvider;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
public class GoogleSsoProviderService implements SsoProviderService {

    private static final Logger logger = LoggerFactory.getLogger(GoogleSsoProviderService.class);

    @Value("${app.auth.sso.google.client-id:mock-google-client-id}")
    private String googleClientId;

    private GoogleIdTokenVerifier verifier;

    private synchronized GoogleIdTokenVerifier getVerifier() {
        if (verifier == null) {
            GoogleIdTokenVerifier.Builder builder = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(),
                    GsonFactory.getDefaultInstance()
            );
            if (googleClientId != null && !googleClientId.isBlank() && !"mock-google-client-id".equals(googleClientId)) {
                builder.setAudience(Collections.singletonList(googleClientId));
            }
            verifier = builder.build();
        }
        return verifier;
    }

    public void setVerifier(GoogleIdTokenVerifier verifier) {
        this.verifier = verifier;
    }

    @Override
    public AuthProvider getProvider() {
        return AuthProvider.GOOGLE;
    }

    @Override
    public SsoUserInfo verifyAndExtractUser(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new IllegalArgumentException("Google ID token cannot be null or empty");
        }

        try {
            GoogleIdToken googleIdToken = getVerifier().verify(idToken);
            if (googleIdToken != null) {
                GoogleIdToken.Payload payload = googleIdToken.getPayload();
                String providerId = payload.getSubject();
                String email = payload.getEmail();
                Boolean emailVerified = payload.getEmailVerified();
                String name = (String) payload.get("name");
                String picture = (String) payload.get("picture");

                if (name == null && email != null) {
                    name = email.split("@")[0];
                }

                if (email != null && providerId != null && (emailVerified == null || emailVerified)) {
                    return new SsoUserInfo(providerId, email, name, picture, AuthProvider.GOOGLE);
                }
            }
        } catch (Exception e) {
            logger.warn("Cryptographic verification of Google ID token failed: {}", e.getMessage());
        }

        throw new IllegalArgumentException("Invalid, unverified, or expired Google ID token");
    }
}
