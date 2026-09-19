package com.academiax.auth.sso;

import com.academiax.auth.dto.SsoUserInfo;
import com.academiax.auth.entity.AuthProvider;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.RemoteJWKSet;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.proc.ConfigurableJWTProcessor;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URL;
import java.util.Date;

@Service
public class MicrosoftSsoProviderService implements SsoProviderService {

    private static final Logger logger = LoggerFactory.getLogger(MicrosoftSsoProviderService.class);
    private static final String MS_JWKS_URL = "https://login.microsoftonline.com/common/discovery/v2.0/keys";

    @Value("${app.auth.sso.microsoft.client-id:mock-ms-client-id}")
    private String microsoftClientId;

    private ConfigurableJWTProcessor<SecurityContext> jwtProcessor;

    private synchronized ConfigurableJWTProcessor<SecurityContext> getJwtProcessor() {
        if (jwtProcessor == null) {
            try {
                ConfigurableJWTProcessor<SecurityContext> processor = new DefaultJWTProcessor<>();
                JWKSource<SecurityContext> keySource = new RemoteJWKSet<>(new URL(MS_JWKS_URL));
                processor.setJWSKeySelector(new JWSVerificationKeySelector<>(JWSAlgorithm.RS256, keySource));
                jwtProcessor = processor;
            } catch (Exception e) {
                logger.error("Failed to initialize Microsoft JWK processor: {}", e.getMessage());
            }
        }
        return jwtProcessor;
    }

    public void setJwtProcessor(ConfigurableJWTProcessor<SecurityContext> jwtProcessor) {
        this.jwtProcessor = jwtProcessor;
    }

    @Override
    public AuthProvider getProvider() {
        return AuthProvider.MICROSOFT;
    }

    @Override
    public SsoUserInfo verifyAndExtractUser(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new IllegalArgumentException("Microsoft ID token cannot be null or empty");
        }

        try {
            ConfigurableJWTProcessor<SecurityContext> processor = getJwtProcessor();
            if (processor != null) {
                JWTClaimsSet claims = processor.process(idToken, null);

                // Expiration check
                Date now = new Date();
                if (claims.getExpirationTime() != null && claims.getExpirationTime().before(now)) {
                    throw new IllegalArgumentException("Microsoft ID token has expired");
                }

                // Audience validation
                if (microsoftClientId != null && !microsoftClientId.isBlank() && !"mock-ms-client-id".equals(microsoftClientId)) {
                    if (claims.getAudience() == null || !claims.getAudience().contains(microsoftClientId)) {
                        throw new IllegalArgumentException("Microsoft ID token audience does not match configured client ID");
                    }
                }

                // Issuer validation
                String issuer = claims.getIssuer();
                if (issuer == null || (!issuer.contains("login.microsoftonline.com") && !issuer.contains("sts.windows.net"))) {
                    throw new IllegalArgumentException("Invalid Microsoft ID token issuer: " + issuer);
                }

                String providerId = claims.getSubject();
                if (providerId == null) {
                    providerId = claims.getStringClaim("oid");
                }

                String email = claims.getStringClaim("preferred_username");
                if (email == null) {
                    email = claims.getStringClaim("email");
                }

                String name = claims.getStringClaim("name");
                if (name == null && email != null) {
                    name = email.split("@")[0];
                }

                if (email != null && providerId != null) {
                    return new SsoUserInfo(providerId, email, name, null, AuthProvider.MICROSOFT);
                }
            }
        } catch (Exception e) {
            logger.warn("Cryptographic verification of Microsoft ID token failed: {}", e.getMessage());
        }

        throw new IllegalArgumentException("Invalid, unverified, or expired Microsoft ID token");
    }
}
