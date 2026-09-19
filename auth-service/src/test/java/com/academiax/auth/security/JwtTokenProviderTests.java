package com.academiax.auth.security;

import com.academiax.auth.entity.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTests {

    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtSecret", "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970");
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtExpirationMs", 3600000L);
    }

    @Test
    void validateConfiguration_MissingSecret_ThrowsIllegalStateException() {
        JwtTokenProvider unconfiguredProvider = new JwtTokenProvider();
        IllegalStateException ex = assertThrows(IllegalStateException.class, unconfiguredProvider::validateConfiguration);
        assertTrue(ex.getMessage().contains("JWT Secret is not configured"));
    }

    @Test
    void generateToken_And_ExtractClaims_Success() {
        String token = jwtTokenProvider.generateToken("testuser", Role.INSTRUCTOR);

        assertNotNull(token);
        assertTrue(jwtTokenProvider.validateToken(token));
        assertEquals("testuser", jwtTokenProvider.extractUsername(token));
        assertEquals(Role.INSTRUCTOR, jwtTokenProvider.extractRole(token));
    }

    @Test
    void validateToken_InvalidToken_ReturnsFalse() {
        assertFalse(jwtTokenProvider.validateToken("invalid.jwt.token"));
        assertFalse(jwtTokenProvider.validateToken(""));
        assertFalse(jwtTokenProvider.validateToken(null));
    }

    @Test
    void validateToken_ExpiredToken_ReturnsFalse() {
        JwtTokenProvider shortLivedProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(shortLivedProvider, "jwtSecret", "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970");
        ReflectionTestUtils.setField(shortLivedProvider, "jwtExpirationMs", -1000L); // Already expired

        String expiredToken = shortLivedProvider.generateToken("expiredUser", Role.STUDENT);

        assertFalse(jwtTokenProvider.validateToken(expiredToken));
    }
}
