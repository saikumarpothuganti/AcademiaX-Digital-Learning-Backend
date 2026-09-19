package com.academiax.auth.sso;

import com.academiax.auth.dto.SsoUserInfo;
import com.academiax.auth.entity.AuthProvider;

public interface SsoProviderService {

    AuthProvider getProvider();

    SsoUserInfo verifyAndExtractUser(String idToken);
}
