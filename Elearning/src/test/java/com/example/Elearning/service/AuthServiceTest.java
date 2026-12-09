package com.example.Elearning.service;

import com.example.Elearning.dto.request.LoginRequest;
import com.example.Elearning.dto.response.AuthResponse;
import com.example.Elearning.entity.Profile;
import com.example.Elearning.entity.RefreshToken;
import com.example.Elearning.entity.Role;
import com.example.Elearning.entity.User;
import com.example.Elearning.enums.UserStatus;
import com.example.Elearning.exception.AppException;
import com.example.Elearning.exception.AuthException;
import com.example.Elearning.repository.ProfileRepository;
import com.example.Elearning.repository.RoleRepository;
import com.example.Elearning.repository.UserRepository;
import com.example.Elearning.service.impl.RefreshTokenServiceImpl;
import com.example.Elearning.utils.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private AuthService authService;

    private User mockUser;
    private Role mockRole;

    @BeforeEach
    void setUp() {
        mockRole = new Role();
        mockRole.setName("STUDENT");

        mockUser = new User();
        mockUser.setId("user-123");
        mockUser.setEmail("test@example.com");
        mockUser.setUserName("testuser");
        mockUser.setPasswordHash("encoded_password");
        mockUser.setStatus(UserStatus.ACTIVE);
        mockUser.setRoles(Collections.singleton(mockRole));
    }

    @Test
    void login_Success() {
        // Arrange
        LoginRequest request = new LoginRequest("test@example.com", "password123", false);

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches("password123", "encoded_password")).thenReturn(true);
        when(jwtUtil.generateAccessToken(mockUser)).thenReturn("mock_access_token");
        when(refreshTokenService.createRefreshToken(anyString())).thenReturn("mock_refresh_token");

        // Act
        AuthResponse response = authService.login(request);

        // Assert
        assertNotNull(response);
        assertTrue(response.isSuccess());
        assertEquals("mock_access_token", response.getToken());
        assertEquals("mock_refresh_token", response.getRefreshToken());
        assertEquals("test@example.com", response.getEmail());
        assertEquals("STUDENT", response.getRole());
    }

    @Test
    void login_WrongPassword_ThrowsException() {
        // Arrange
        LoginRequest request = new LoginRequest("test@example.com", "wrong_password", false);

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches("wrong_password", "encoded_password")).thenReturn(false);

        // Act & Assert
        AuthException exception = assertThrows(AuthException.class, () -> authService.login(request));
        assertEquals("Email hoặc mật khẩu không chính xác", exception.getMessage());
        assertEquals("INVALID_CREDENTIALS", exception.getCode());
    }

    @Test
    void login_LockedUser_ThrowsException() {
        // Arrange
        mockUser.setStatus(UserStatus.BANNED);
        LoginRequest request = new LoginRequest("test@example.com", "password123", false);

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches("password123", "encoded_password")).thenReturn(true);

        // Act & Assert
        AuthException exception = assertThrows(AuthException.class, () -> authService.login(request));
        assertEquals("Tài khoản đã bị khóa hoặc bị vô hiệu hóa", exception.getMessage());
        assertEquals("ACCOUNT_LOCKED", exception.getCode());
    }

    @Test
    void refreshToken_ReturnsDisplayNameAndRotatesToken() {
        RefreshToken oldToken = RefreshToken.builder()
                .token("old-rt")
                .username("test@example.com")
                .expiryTime(Instant.now().plusSeconds(3600))
                .revoked(false)
                .build();
        Profile profile = new Profile();
        profile.setFullName("Nguyen Van A");

        when(refreshTokenService.verifyRefreshToken("old-rt")).thenReturn(oldToken);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));
        when(jwtUtil.generateAccessToken(mockUser)).thenReturn("new-access-token");
        when(refreshTokenService.createRefreshToken("test@example.com")).thenReturn("new-rt");
        when(profileRepository.findByUserId("user-123")).thenReturn(profile);

        AuthResponse response = authService.refreshToken("old-rt");

        assertTrue(response.isSuccess());
        assertEquals("new-access-token", response.getToken());
        assertEquals("new-rt", response.getRefreshToken());
        assertEquals("Nguyen Van A", response.getName());
        verify(refreshTokenService).revokeToken(oldToken);
    }

    @Test
    void logout_UsesIdempotentRevokeWithoutReuseAttackTrigger() {
        authService.logout("some-token");

        verify(refreshTokenService).revokeTokenIfPresent("some-token");
        verify(refreshTokenService, never()).verifyRefreshToken(anyString());
        verify(refreshTokenService, never()).revokeAllTokensForUser(anyString());
    }

    @Test
    void reuseAttackTransactionalAnnotations_DoNotRollbackOnAppException() throws Exception {
        Method authRefresh = AuthService.class.getMethod("refreshToken", String.class);
        Transactional authTx = authRefresh.getAnnotation(Transactional.class);
        assertNotNull(authTx, "AuthService.refreshToken must have @Transactional(noRollbackFor = AppException.class)");
        assertTrue(Arrays.asList(authTx.noRollbackFor()).contains(AppException.class));

        Method verifyRt = RefreshTokenServiceImpl.class.getMethod("verifyRefreshToken", String.class);
        Transactional rtTx = verifyRt.getAnnotation(Transactional.class);
        assertNotNull(rtTx, "RefreshTokenServiceImpl.verifyRefreshToken must have @Transactional(noRollbackFor = AppException.class)");
        assertTrue(Arrays.asList(rtTx.noRollbackFor()).contains(AppException.class));
    }
}
