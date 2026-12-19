package com.example.webback.user;

import com.example.webback.common.exception.BadRequestException;
import com.example.webback.common.exception.ResourceNotFoundException;
import com.example.webback.common.service.CloudinaryService;
import com.example.webback.user.dto.ChangePasswordRequest;
import com.example.webback.user.dto.UpdateProfileRequest;
import com.example.webback.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CloudinaryService cloudinaryService;

    public UserResponse getProfile(Long userId) {
        User user = getUserById(userId);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = getUserById(userId);
        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone());
        user.setAddress(request.getAddress());
        if (request.getAvatarUrl() != null) {
            user.setAvatarUrl(request.getAvatarUrl());
        }
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateAvatar(Long userId, MultipartFile file) {
        User user = getUserById(userId);
        String avatarUrl = cloudinaryService.uploadImage(file, "avatars");
        user.setAvatarUrl(avatarUrl);
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = getUserById(userId);
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Mật khẩu hiện tại không đúng");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    public Page<UserResponse> getUsers(String keyword, UserRole role, Boolean isActive, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        return userRepository.searchUsers(normalizedKeyword, role, isActive, pageable)
                .map(UserResponse::from);
    }

    @Transactional
    public UserResponse updateUserStatus(Long targetUserId, Long currentAdminId, Boolean isActive) {
        if (targetUserId.equals(currentAdminId) && Boolean.FALSE.equals(isActive)) {
            throw new BadRequestException("Không thể tự vô hiệu hóa tài khoản của chính mình");
        }
        User user = getUserById(targetUserId);
        user.setIsActive(isActive);
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public void deleteUserByAdmin(Long targetUserId) {
        User user = getUserById(targetUserId);
        if (user.getRole() == UserRole.ADMIN) {
            throw new BadRequestException("Không thể xóa tài khoản quản trị viên");
        }
        userRepository.delete(user);
    }

    public User getUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));
    }
}
