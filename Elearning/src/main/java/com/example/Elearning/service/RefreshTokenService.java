package com.example.Elearning.service;

import com.example.Elearning.entity.RefreshToken;

public interface RefreshTokenService {

    String createRefreshToken(String username);

    RefreshToken verifyRefreshToken(String tokenStr);

    void revokeToken(RefreshToken refreshToken);

    void revokeTokenIfPresent(String tokenStr);

    void revokeAllTokensForUser(String username);
}
