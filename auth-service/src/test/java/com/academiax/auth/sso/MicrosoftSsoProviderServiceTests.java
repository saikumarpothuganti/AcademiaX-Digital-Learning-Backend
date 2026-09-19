package com.academiax.auth.sso;

import com.academiax.auth.dto.SsoUserInfo;
import com.academiax.auth.entity.AuthProvider;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.proc.ConfigurableJWTProcessor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MicrosoftSsoProviderServiceTests {

    @Mock
    private ConfigurableJWTProcessor<SecurityContext> mockJwtProcessor;

    private MicrosoftSsoProviderService microsoftSsoProviderService;

    @BeforeEach
    void setUp() {
        microsoftSsoProviderService = new MicrosoftSsoProviderService();
        microsoftSsoProviderService.setJwtProcessor(mockJwtProcessor);
    }

    @Test
    void getProvider_ReturnsMicrosoft() {
        assertEquals(AuthProvider.MICROSOFT, microsoftSsoProviderService.getProvider());
    }

    @Test
    void verifyAndExtractUser_ValidToken_ReturnsSsoUserInfo() throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("ms-oid-12345")
                .issuer("https://login.microsoftonline.com/common/v2.0")
                .expirationTime(new Date(System.currentTimeMillis() + 3600000))
                .claim("preferred_username", "user@outlook.com")
                .claim("name", "Test MS User")
                .build();

        when(mockJwtProcessor.process(eq("valid.ms.token"), any())).thenReturn(claims);

        SsoUserInfo userInfo = microsoftSsoProviderService.verifyAndExtractUser("valid.ms.token");

        assertNotNull(userInfo);
        assertEquals("ms-oid-12345", userInfo.getProviderId());
        assertEquals("user@outlook.com", userInfo.getEmail());
        assertEquals("Test MS User", userInfo.getName());
        assertEquals(AuthProvider.MICROSOFT, userInfo.getProvider());
    }

    @Test
    void verifyAndExtractUser_ExpiredToken_ThrowsException() throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("ms-oid-12345")
                .issuer("https://login.microsoftonline.com/common/v2.0")
                .expirationTime(new Date(System.currentTimeMillis() - 3600000))
                .claim("preferred_username", "user@outlook.com")
                .build();

        when(mockJwtProcessor.process(eq("expired.ms.token"), any())).thenReturn(claims);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> microsoftSsoProviderService.verifyAndExtractUser("expired.ms.token"));

        assertTrue(ex.getMessage().contains("Invalid, unverified, or expired Microsoft ID token"));
    }

    @Test
    void verifyAndExtractUser_InvalidIssuer_ThrowsException() throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("ms-oid-12345")
                .issuer("https://untrusted-issuer.com")
                .expirationTime(new Date(System.currentTimeMillis() + 3600000))
                .claim("preferred_username", "user@outlook.com")
                .build();

        when(mockJwtProcessor.process(eq("badissuer.ms.token"), any())).thenReturn(claims);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> microsoftSsoProviderService.verifyAndExtractUser("badissuer.ms.token"));

        assertTrue(ex.getMessage().contains("Invalid, unverified, or expired Microsoft ID token"));
    }

    @Test
    void verifyAndExtractUser_NullOrBlankToken_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> microsoftSsoProviderService.verifyAndExtractUser(null));
        assertThrows(IllegalArgumentException.class, () -> microsoftSsoProviderService.verifyAndExtractUser(""));
    }
}
