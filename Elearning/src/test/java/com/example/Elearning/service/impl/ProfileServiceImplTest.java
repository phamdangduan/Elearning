package com.example.Elearning.service.impl;

import com.example.Elearning.dto.request.ProfileUpdateRequest;
import com.example.Elearning.dto.response.ProfileResponse;
import com.example.Elearning.entity.Profile;
import com.example.Elearning.entity.Role;
import com.example.Elearning.entity.User;
import com.example.Elearning.enums.UserStatus;
import com.example.Elearning.exception.AppException;
import com.example.Elearning.exception.ErrorCode;
import com.example.Elearning.mapper.ProfileMapper;
import com.example.Elearning.repository.ProfileRepository;
import com.example.Elearning.repository.UserRepository;
import com.example.Elearning.service.FileStorageService;
import com.example.Elearning.service.RefreshTokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProfileServiceImplTest {

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProfileMapper profileMapper;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private ProfileServiceImpl profileService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(String userId, String role) {
        Jwt jwt = Jwt.withTokenValue("mock-jwt")
                .header("alg", "HS512")
                .claim("userId", userId)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
        var auth = new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority(role)));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private User buildUser(String id, String email, String roleName, UserStatus status) {
        Role role = new Role();
        role.setName(roleName);
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setPasswordHash("encoded-old");
        user.setStatus(status);
        user.setRoles(Set.of(role));
        return user;
    }

    private ProfileResponse buildFullResponse(String id, String email) {
        return ProfileResponse.builder()
                .id(id)
                .fullName("Giang Vien A")
                .email(email)
                .phone("0901234567")
                .dob(LocalDate.of(1995, 1, 1))
                .address("123 Nguyen Hue")
                .gender("MALE")
                .status("ACTIVE")
                .roles(List.of("TEACHER"))
                .bio("Senior Engineer")
                .avatar("https://cdn.example.com/a.png")
                .build();
    }

    @Test
    void getPublicProfile_AsGuest_ForActiveInstructor_SanitizesPii() {
        User teacher = buildUser("teacher-1", "gv@example.com", "TEACHER", UserStatus.ACTIVE);
        Profile profile = new Profile();
        profile.setUser(teacher);

        when(profileRepository.findByUserId("teacher-1")).thenReturn(profile);
        when(profileMapper.toProfileResponse(profile)).thenReturn(buildFullResponse("teacher-1", "gv@example.com"));

        ProfileResponse res = profileService.getPublicProfile("teacher-1");

        assertEquals("Giang Vien A", res.getFullName());
        assertEquals("Senior Engineer", res.getBio());
        assertEquals("https://cdn.example.com/a.png", res.getAvatar());
        assertNull(res.getEmail());
        assertNull(res.getPhone());
        assertNull(res.getDob());
        assertNull(res.getAddress());
        assertNull(res.getGender());
        assertNull(res.getStatus());
        assertNull(res.getRoles());
    }

    @Test
    void getPublicProfile_AsGuest_ForStudent_ThrowsProfileNotFound() {
        User student = buildUser("student-1", "sv@example.com", "STUDENT", UserStatus.ACTIVE);
        Profile profile = new Profile();
        profile.setUser(student);

        when(profileRepository.findByUserId("student-1")).thenReturn(profile);

        AppException ex = assertThrows(AppException.class,
                () -> profileService.getPublicProfile("student-1"));
        assertEquals(ErrorCode.PROFILE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void getPublicProfile_AsAdmin_ReturnsFullPiiForAnyUser() {
        authenticateAs("admin-1", "ROLE_ADMIN");
        User student = buildUser("student-1", "sv@example.com", "STUDENT", UserStatus.ACTIVE);
        Profile profile = new Profile();
        profile.setUser(student);

        when(profileRepository.findByUserId("student-1")).thenReturn(profile);
        when(profileMapper.toProfileResponse(profile)).thenReturn(buildFullResponse("student-1", "sv@example.com"));

        ProfileResponse res = profileService.getPublicProfile("student-1");

        assertEquals("sv@example.com", res.getEmail());
        assertEquals("0901234567", res.getPhone());
    }

    @Test
    void getAllInstructors_AsGuest_SupportsTeacherAndInstructorRolesAndSanitizesPii() {
        Profile p1 = new Profile();
        p1.setUser(buildUser("t1", "t1@example.com", "TEACHER", UserStatus.ACTIVE));
        Profile p2 = new Profile();
        p2.setUser(buildUser("t2", "t2@example.com", "INSTRUCTOR", UserStatus.ACTIVE));
        Profile p3 = new Profile();
        p3.setUser(buildUser("t3", "t3@example.com", "TEACHER", UserStatus.BANNED));

        when(profileRepository.findAll()).thenReturn(List.of(p1, p2, p3));
        when(profileMapper.toProfileResponse(p1)).thenReturn(buildFullResponse("t1", "t1@example.com"));
        when(profileMapper.toProfileResponse(p2)).thenReturn(buildFullResponse("t2", "t2@example.com"));

        List<ProfileResponse> list = profileService.getAllInstructors();

        assertEquals(2, list.size());
        assertTrue(list.stream().allMatch(r -> r.getEmail() == null && r.getPhone() == null));
    }

    @Test
    void getAllInstructors_AsAdmin_KeepsEmailAndStatus() {
        authenticateAs("admin-1", "ROLE_ADMIN");
        Profile p1 = new Profile();
        p1.setUser(buildUser("t1", "t1@example.com", "TEACHER", UserStatus.ACTIVE));

        when(profileRepository.findAll()).thenReturn(List.of(p1));
        when(profileMapper.toProfileResponse(p1)).thenReturn(buildFullResponse("t1", "t1@example.com"));

        List<ProfileResponse> list = profileService.getAllInstructors();

        assertEquals(1, list.size());
        assertEquals("t1@example.com", list.get(0).getEmail());
        assertEquals("ACTIVE", list.get(0).getStatus());
    }

    @Test
    void updateProfile_WhenEmailChanges_RevokesAllTokensForOldEmail() {
        User user = buildUser("u1", "old@example.com", "STUDENT", UserStatus.ACTIVE);
        Profile profile = new Profile();
        profile.setUser(user);
        ProfileUpdateRequest req = ProfileUpdateRequest.builder()
                .email("new@example.com")
                .build();

        when(profileRepository.findByUserId("u1")).thenReturn(profile);
        when(userRepository.findById("u1")).thenReturn(Optional.of(user));
        when(userRepository.findByEmail("new@example.com")).thenReturn(Optional.empty());
        when(profileRepository.save(profile)).thenReturn(profile);
        when(profileMapper.toProfileResponse(profile)).thenReturn(buildFullResponse("u1", "new@example.com"));

        profileService.updateProfile(req, "u1");

        assertEquals("new@example.com", user.getEmail());
        verify(userRepository).save(user);
        verify(refreshTokenService).revokeAllTokensForUser("old@example.com");
    }

    @Test
    void changePassword_RevokesAllRefreshTokens() {
        User user = buildUser("u1", "user@example.com", "STUDENT", UserStatus.ACTIVE);
        when(userRepository.findById("u1")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("oldPass", "encoded-old")).thenReturn(true);
        when(passwordEncoder.encode("newPass123")).thenReturn("encoded-new");

        profileService.changePassword("u1", "oldPass", "newPass123");

        assertEquals("encoded-new", user.getPasswordHash());
        verify(userRepository).save(user);
        verify(refreshTokenService).revokeAllTokensForUser("user@example.com");
    }

    @Test
    void updateUserStatus_WhenBanned_SavesUserAndRevokesAllTokens() {
        User user = buildUser("u1", "banned@example.com", "STUDENT", UserStatus.ACTIVE);
        Profile profile = new Profile();
        profile.setUser(user);

        when(profileRepository.findByUserId("u1")).thenReturn(profile);
        when(profileMapper.toProfileResponse(profile)).thenReturn(buildFullResponse("u1", "banned@example.com"));

        profileService.updateUserStatus("u1", UserStatus.BANNED);

        assertEquals(UserStatus.BANNED, user.getStatus());
        verify(userRepository).save(user);
        verify(refreshTokenService).revokeAllTokensForUser("banned@example.com");
    }
}
