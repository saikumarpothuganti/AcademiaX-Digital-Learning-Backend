package com.academiax.auth.dto;

import com.academiax.auth.entity.Role;
import jakarta.validation.constraints.NotBlank;

public class SsoLoginRequest {

    @NotBlank(message = "ID Token or Auth Credential is required")
    private String idToken;

    private Role role = Role.STUDENT;

    public SsoLoginRequest() {
    }

    public SsoLoginRequest(String idToken, Role role) {
        this.idToken = idToken;
        if (role != null) {
            this.role = role;
        }
    }

    public String getIdToken() {
        return idToken;
    }

    public void setIdToken(String idToken) {
        this.idToken = idToken;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        if (role != null) {
            this.role = role;
        }
    }
}
