package com.example.Elearning.service.impl;

import com.example.Elearning.dto.request.ProfileUpdateRequest;
import com.example.Elearning.dto.response.ProfileResponse;
import com.example.Elearning.entity.Profile;
import com.example.Elearning.entity.User;
import com.example.Elearning.enums.UserStatus;
import com.example.Elearning.exception.AppException;
import com.example.Elearning.exception.ErrorCode;
import com.example.Elearning.mapper.ProfileMapper;
import com.example.Elearning.security.CurrentUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.example.Elearning.repository.ProfileRepository;
import com.example.Elearning.repository.UserRepository;
import com.example.Elearning.service.FileStorageService;
import com.example.Elearning.service.ProfileService;
import com.example.Elearning.service.RefreshTokenService;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
public class ProfileServiceImpl implements ProfileService {

    ProfileRepository profileRepository;
    UserRepository userRepository;
    ProfileMapper profileMapper;
    FileStorageService fileStorageService;
    PasswordEncoder passwordEncoder;
    RefreshTokenService refreshTokenService;

    @Override
    public ProfileResponse getMyProfile(String userId) {
        var profile = profileRepository.findByUserId(userId);
        if (profile == null) {
            throw new AppException(ErrorCode.PROFILE_NOT_FOUND);
        }
        return profileMapper.toProfileResponse(profile);
    }

    @Override
    public ProfileResponse getPublicProfile(String userId) {
        var profile = profileRepository.findByUserId(userId);
        if (profile == null) {
            throw new AppException(ErrorCode.PROFILE_NOT_FOUND);
        }

        boolean canViewPrivate = CurrentUser.isAdmin()
                || userId.equals(CurrentUser.getUserIdOrNull());
        if (canViewPrivate) {
            return profileMapper.toProfileResponse(profile);
        }

        User user = profile.getUser();
        if (!isActiveInstructor(user)) {
            throw new AppException(ErrorCode.PROFILE_NOT_FOUND);
        }

        return sanitizeForPublic(profileMapper.toProfileResponse(profile));
    }

    @Override
    @Transactional
    @CacheEvict(value = "courses", allEntries = true)
    public ProfileResponse updateProfile(ProfileUpdateRequest request, String userId) {
        var profile = profileRepository.findByUserId(userId);
        if (profile == null) {
            throw new AppException(ErrorCode.PROFILE_NOT_FOUND);
        }

        var user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        if (request.getEmail() != null && !request.getEmail().trim().isEmpty()
                && !request.getEmail().trim().equalsIgnoreCase(user.getEmail())) {
            String oldEmail = user.getEmail();
            String newEmail = request.getEmail().trim();
            // Check if email already exists for another user
            var existingUser = userRepository.findByEmail(newEmail);
            if (existingUser.isPresent()) {
                throw new AppException(ErrorCode.EMAIL_EXISTED);
            }
            user.setEmail(newEmail);
            userRepository.save(user);
            // Thu hồi toàn bộ refresh token gắn với email cũ để tránh chiếm đoạt tài khoản nếu email cũ được đăng ký lại
            refreshTokenService.revokeAllTokensForUser(oldEmail);
        }

        profileMapper.update(profile, request);
        return profileMapper.toProfileResponse(profileRepository.save(profile));
    }

    @Override
    public List<ProfileResponse> getAll() {
        return profileRepository.findAll()
                .stream()
                .map(profileMapper::toProfileResponse)
                .toList();
    }

    @Override
    public List<ProfileResponse> getAllInstructors() {
        boolean isAdmin = CurrentUser.isAdmin();
        return profileRepository.findAll().stream()
                .filter(profile -> isActiveInstructor(profile.getUser()))
                .map(profileMapper::toProfileResponse)
                .map(resp -> isAdmin ? resp : sanitizeForPublic(resp))
                .collect(Collectors.toList());
    }

    private boolean isActiveInstructor(User user) {
        if (user == null || user.getRoles() == null) {
            return false;
        }
        boolean isTeacher = user.getRoles().stream()
                .anyMatch(role -> "TEACHER".equals(role.getName()) || "INSTRUCTOR".equals(role.getName()));
        return isTeacher && user.getStatus() == UserStatus.ACTIVE;
    }

    private ProfileResponse sanitizeForPublic(ProfileResponse response) {
        response.setEmail(null);
        response.setPhone(null);
        response.setDob(null);
        response.setAddress(null);
        response.setGender(null);
        response.setStatus(null);
        response.setRoles(null);
        return response;
    }

    @Override
    @CacheEvict(value = "courses", allEntries = true)
    public String uploadAvatar(MultipartFile avatar, String userId) {
        var profile = profileRepository.findByUserId(userId);
        if (profile == null) {
            throw new AppException(ErrorCode.PROFILE_NOT_FOUND);
        }
        
        // Upload to Cloudinary
        var uploadResult = fileStorageService.uploadImage(avatar, "avatars");
        String avatarUrl = uploadResult.getUrl();
        
        // Update profile
        profile.setAvatar(avatarUrl);
        profileRepository.save(profile);
        
        return avatarUrl;
    }

    @Override
    @Transactional
    @CacheEvict(value = "courses", allEntries = true)
    public ProfileResponse updateUserStatus(String userId, UserStatus status) {
        var profile = profileRepository.findByUserId(userId);
        if (profile == null) {
            throw new AppException(ErrorCode.PROFILE_NOT_FOUND);
        }

        User user = profile.getUser();
        if (user == null) {
            throw new AppException(ErrorCode.USER_NOT_FOUND);
        }

        // Update user status
        user.setStatus(status);
        userRepository.save(user);
        profileRepository.save(profile);

        // Khóa tài khoản → thu hồi mọi refresh token, không chỉ dựa vào bước kiểm tra status lúc refresh
        if (status != UserStatus.ACTIVE) {
            refreshTokenService.revokeAllTokensForUser(user.getEmail());
        }

        return profileMapper.toProfileResponse(profile);
    }

    @Override
    @CacheEvict(value = "courses", allEntries = true)
    public void deleteUser(String userId) {
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        
        // Xóa user (cascade sẽ xóa profile và tất cả courses, enrollments, reviews...)
        userRepository.delete(user);
        
        log.info("Deleted user and all related data: {}", userId);
    }

    @Override
    @Transactional
    public void changePassword(String userId, String oldPassword, String newPassword) {
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new AppException(ErrorCode.PASSWORD_INVALID);
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        refreshTokenService.revokeAllTokensForUser(user.getEmail());
        log.info("Successfully changed password and revoked all refresh tokens for user: {}", userId);
    }

}
