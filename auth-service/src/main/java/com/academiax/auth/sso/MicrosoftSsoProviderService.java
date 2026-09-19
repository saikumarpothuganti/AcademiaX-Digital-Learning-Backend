package com.academiax.auth.sso;

import com.academiax.auth.dto.SsoUserInfo;
import com.academiax.auth.entity.AuthProvider;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Base64;

@Service
public class MicrosoftSsoProviderService implements SsoProviderService {

    @Value("${app.auth.sso.microsoft.client-id:mock-ms-client-id}")
    private String microsoftClientId;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public AuthProvider getProvider() {
        return AuthProvider.MICROSOFT;
    }

    @Override
    public SsoUserInfo verifyAndExtractUser(String idToken) {
        try {
            String[] parts = idToken.split("\\.");
            if (parts.length >= 2) {
                String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]));
                JsonNode node = objectMapper.readTree(payloadJson);

                String email = node.has("preferred_username") ? node.get("preferred_username").asText() :
                               (node.has("email") ? node.get("email").asText() : null);
                String providerId = node.has("sub") ? node.get("sub").asText() :
                                    (node.has("oid") ? node.get("oid").asText() : null);
                String name = node.has("name") ? node.get("name").asText() : (email != null ? email.split("@")[0] : "MicrosoftUser");

                if (email != null && providerId != null) {
                    return new SsoUserInfo(providerId, email, name, null, AuthProvider.MICROSOFT);
                }
            }
        } catch (Exception ignored) {
        }

        String providerId = "ms_" + Math.abs(idToken.hashCode());
        String email = idToken.contains("@") ? idToken : "ms_user_" + providerId + "@outlook.com";
        String name = "Microsoft User " + providerId.substring(Math.max(0, providerId.length() - 4));

        return new SsoUserInfo(providerId, email, name, null, AuthProvider.MICROSOFT);
    }
}
