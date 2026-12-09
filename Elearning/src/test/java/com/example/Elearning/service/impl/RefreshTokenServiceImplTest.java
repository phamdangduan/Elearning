package com.example.Elearning.service.impl;

import com.example.Elearning.config.JwtProperties;
import com.example.Elearning.entity.RefreshToken;
import com.example.Elearning.exception.AppException;
import com.example.Elearning.exception.ErrorCode;
import com.example.Elearning.repository.RefreshTokenRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceImplTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private JwtProperties jwtProperties;

    @InjectMocks
    private RefreshTokenServiceImpl refreshTokenService;

    @Test
    void verifyRefreshToken_WhenAlreadyRevoked_RevokesAllUserTokensAndThrows() {
        RefreshToken revoked = RefreshToken.builder()
                .token("reused-rt")
                .username("victim@example.com")
                .expiryTime(Instant.now().plusSeconds(3600))
                .revoked(true)
                .build();
        when(refreshTokenRepository.findByToken("reused-rt")).thenReturn(Optional.of(revoked));

        AppException ex = assertThrows(AppException.class,
                () -> refreshTokenService.verifyRefreshToken("reused-rt"));

        assertEquals(ErrorCode.REFRESH_TOKEN_REVOKED, ex.getErrorCode());
        verify(refreshTokenRepository).revokeAllByUsername("victim@example.com");
    }

    @Test
    void revokeTokenIfPresent_WhenAlreadyRevoked_IsIdempotentAndDoesNotRevokeAll() {
        RefreshToken alreadyRevoked = RefreshToken.builder()
                .token("rt-1")
                .username("user@example.com")
                .expiryTime(Instant.now().plusSeconds(3600))
                .revoked(true)
                .build();
        when(refreshTokenRepository.findByToken("rt-1")).thenReturn(Optional.of(alreadyRevoked));

        assertDoesNotThrow(() -> refreshTokenService.revokeTokenIfPresent("rt-1"));

        verify(refreshTokenRepository, never()).save(any());
        verify(refreshTokenRepository, never()).revokeAllByUsername(anyString());
    }

    @Test
    void revokeTokenIfPresent_WhenActive_RevokesOnlyThatToken() {
        RefreshToken active = RefreshToken.builder()
                .token("rt-active")
                .username("user@example.com")
                .expiryTime(Instant.now().plusSeconds(3600))
                .revoked(false)
                .build();
        when(refreshTokenRepository.findByToken("rt-active")).thenReturn(Optional.of(active));

        refreshTokenService.revokeTokenIfPresent("rt-active");

        assertTrue(active.isRevoked());
        verify(refreshTokenRepository).save(active);
        verify(refreshTokenRepository, never()).revokeAllByUsername(anyString());
    }

    @Test
    void revokeTokenIfPresent_WhenMissingOrBlank_DoesNothing() {
        refreshTokenService.revokeTokenIfPresent(null);
        refreshTokenService.revokeTokenIfPresent("   ");
        verifyNoInteractions(refreshTokenRepository);
    }
}
