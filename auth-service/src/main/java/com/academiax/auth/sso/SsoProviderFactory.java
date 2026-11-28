package com.academiax.auth.sso;

import com.academiax.auth.entity.AuthProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Factory for SSO provider services.
 * Only GOOGLE is supported after Microsoft SSO removal.
 */
@Component
public class SsoProviderFactory {

    private final Map<AuthProvider, SsoProviderService> providerServiceMap;

    public SsoProviderFactory(List<SsoProviderService> services) {
        this.providerServiceMap = services.stream()
                .collect(java.util.stream.Collectors.toMap(SsoProviderService::getProvider, s -> s));
    }

    public SsoProviderService getService(AuthProvider provider) {
        SsoProviderService service = providerServiceMap.get(provider);
        if (service == null) {
            throw new IllegalArgumentException("Unsupported SSO Provider: " + provider);
        }
        return service;
    }
}
