package com.academiax.auth.dto;

import com.academiax.auth.entity.AuthProvider;

public class SsoUserInfo {

    private String providerId;
    private String email;
    private String name;
    private String pictureUrl;
    private AuthProvider provider;

    public SsoUserInfo() {
    }

    public SsoUserInfo(String providerId, String email, String name, String pictureUrl, AuthProvider provider) {
        this.providerId = providerId;
        this.email = email;
        this.name = name;
        this.pictureUrl = pictureUrl;
        this.provider = provider;
    }

    public String getProviderId() {
        return providerId;
    }

    public void setProviderId(String providerId) {
        this.providerId = providerId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPictureUrl() {
        return pictureUrl;
    }

    public void setPictureUrl(String pictureUrl) {
        this.pictureUrl = pictureUrl;
    }

    public AuthProvider getProvider() {
        return provider;
    }

    public void setProvider(AuthProvider provider) {
        this.provider = provider;
    }
}
