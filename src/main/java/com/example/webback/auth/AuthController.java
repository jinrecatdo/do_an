package com.example.webback.auth;

import com.example.webback.auth.dto.LoginRequest;
import com.example.webback.auth.dto.RegisterRequest;
import com.example.webback.auth.dto.ResendOtpRequest;
import com.example.webback.auth.dto.VerifyOtpRequest;
import com.example.webback.common.ApiResponse;
import com.example.webback.security.CustomUserDetails;
import com.example.webback.user.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Void>> register(@Valid @RequestBody RegisterRequest request) {
        authService.requestRegisterOtp(request);
        return ResponseEntity.ok(ApiResponse.okMessage("Mã OTP đã được gửi về email, vui lòng xác thực trong 5 phút"));
    }

    @PostMapping("/register/verify")
    public ResponseEntity<ApiResponse<UserResponse>> verifyRegisterOtp(@Valid @RequestBody VerifyOtpRequest request) {
        UserResponse user = authService.verifyRegisterOtp(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Xác thực OTP và đăng ký thành công", user));
    }

    @PostMapping("/register/resend-otp")
    public ResponseEntity<ApiResponse<Void>> resendRegisterOtp(@Valid @RequestBody ResendOtpRequest request) {
        authService.resendRegisterOtp(request);
        return ResponseEntity.ok(ApiResponse.okMessage("Mã OTP mới đã được gửi lại về email"));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<UserResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        UserResponse user = authService.login(request, httpRequest, httpResponse);
        return ResponseEntity.ok(ApiResponse.ok("Đăng nhập thành công", user));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request) {
        authService.logout(request);
        return ResponseEntity.ok(ApiResponse.okMessage("Đăng xuất thành công"));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> me(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.ok(authService.getCurrentUser(userDetails)));
    }
}
