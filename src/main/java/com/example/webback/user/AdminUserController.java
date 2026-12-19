package com.example.webback.user;

import com.example.webback.common.ApiResponse;
import com.example.webback.security.CustomUserDetails;
import com.example.webback.user.dto.UpdateUserStatusRequest;
import com.example.webback.user.dto.UserResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<UserResponse>>> getUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) Boolean isActive,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<UserResponse> users = userService.getUsers(keyword, role, isActive, page, size);
        return ResponseEntity.ok(ApiResponse.ok(users));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getUserDetail(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getProfile(id)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserStatus(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentAdmin,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        UserResponse updated = userService.updateUserStatus(id, currentAdmin.getId(), request.getIsActive());
        String message = Boolean.TRUE.equals(request.getIsActive())
                ? "Đã kích hoạt tài khoản người dùng"
                : "Đã vô hiệu hóa tài khoản người dùng";
        return ResponseEntity.ok(ApiResponse.ok(message, updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable Long id) {
        userService.deleteUserByAdmin(id);
        return ResponseEntity.ok(ApiResponse.okMessage("Đã xóa tài khoản người dùng"));
    }
}
