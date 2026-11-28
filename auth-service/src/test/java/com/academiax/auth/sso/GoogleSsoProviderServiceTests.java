package com.academiax.auth.sso;

import com.academiax.auth.dto.SsoUserInfo;
import com.academiax.auth.entity.AuthProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
public class GoogleSsoProviderServiceTests {

    @InjectMocks
    private GoogleSsoProviderService googleSsoProviderService;

    @Test
    void testExchangeCodeForUserInfo_ThrowsWithoutCredentials() {
        // Without setting client id / secret, it should throw IllegalStateException
        ReflectionTestUtils.setField(googleSsoProviderService, "googleClientId", null);
        ReflectionTestUtils.setField(googleSsoProviderService, "googleClientSecret", null);

        assertThrows(IllegalStateException.class, () -> 
            googleSsoProviderService.exchangeCodeForUserInfo("fake-code", "http://redirect")
        );
    }
    
    @Test
    void testGetProvider() {
        assertEquals(AuthProvider.GOOGLE, googleSsoProviderService.getProvider());
    }
}
