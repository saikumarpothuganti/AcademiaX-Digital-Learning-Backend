package com.academiax.auth.sso;

import com.academiax.auth.dto.SsoUserInfo;
import com.academiax.auth.entity.AuthProvider;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.security.GeneralSecurityException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GoogleSsoProviderServiceTests {

    @Mock
    private GoogleIdTokenVerifier mockVerifier;

    @Mock
    private GoogleIdToken mockIdToken;

    private GoogleSsoProviderService googleSsoProviderService;

    @BeforeEach
    void setUp() {
        googleSsoProviderService = new GoogleSsoProviderService();
        googleSsoProviderService.setVerifier(mockVerifier);
    }

    @Test
    void getProvider_ReturnsGoogle() {
        assertEquals(AuthProvider.GOOGLE, googleSsoProviderService.getProvider());
    }

    @Test
    void verifyAndExtractUser_ValidSignedToken_ReturnsSsoUserInfo() throws GeneralSecurityException, IOException {
        GoogleIdToken.Payload payload = new GoogleIdToken.Payload();
        payload.setSubject("google-sub-12345");
        payload.setEmail("testuser@gmail.com");
        payload.setEmailVerified(true);
        payload.set("name", "Test Google User");

        when(mockVerifier.verify("valid.google.token")).thenReturn(mockIdToken);
        when(mockIdToken.getPayload()).thenReturn(payload);

        SsoUserInfo userInfo = googleSsoProviderService.verifyAndExtractUser("valid.google.token");

        assertNotNull(userInfo);
        assertEquals("google-sub-12345", userInfo.getProviderId());
        assertEquals("testuser@gmail.com", userInfo.getEmail());
        assertEquals("Test Google User", userInfo.getName());
        assertEquals(AuthProvider.GOOGLE, userInfo.getProvider());
    }

    @Test
    void verifyAndExtractUser_InvalidSignature_ThrowsException() throws GeneralSecurityException, IOException {
        when(mockVerifier.verify("invalid.google.token")).thenReturn(null);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> googleSsoProviderService.verifyAndExtractUser("invalid.google.token"));

        assertTrue(ex.getMessage().contains("Invalid, unverified, or expired Google ID token"));
    }

    @Test
    void verifyAndExtractUser_VerifierThrowsException_ThrowsIllegalArgumentException() throws GeneralSecurityException, IOException {
        when(mockVerifier.verify("malformed.token")).thenThrow(new IllegalArgumentException("Invalid token format"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> googleSsoProviderService.verifyAndExtractUser("malformed.token"));

        assertTrue(ex.getMessage().contains("Invalid, unverified, or expired Google ID token"));
    }

    @Test
    void verifyAndExtractUser_NullOrBlankToken_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> googleSsoProviderService.verifyAndExtractUser(null));
        assertThrows(IllegalArgumentException.class, () -> googleSsoProviderService.verifyAndExtractUser("   "));
    }
}
