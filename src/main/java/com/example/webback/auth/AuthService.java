package com.example.webback.auth;

import com.example.webback.auth.dto.LoginRequest;
import com.example.webback.auth.dto.RegisterRequest;
import com.example.webback.auth.dto.ResendOtpRequest;
import com.example.webback.auth.dto.VerifyOtpRequest;
import com.example.webback.common.exception.BadRequestException;
import com.example.webback.common.exception.DuplicateResourceException;
import com.example.webback.common.exception.ResourceNotFoundException;
import com.example.webback.security.CustomUserDetails;
import com.example.webback.user.User;
import com.example.webback.user.UserRepository;
import com.example.webback.user.UserRole;
import com.example.webback.user.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.security.SecureRandom;
import java.time.Duration;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final long OTP_EXPIRE_MINUTES = 5;
    private static final String REGISTER_OTP_KEY_PREFIX = "auth:register:otp:";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final EmailService emailService;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private final SecureRandom secureRandom = new SecureRandom();

    public void requestRegisterOtp(RegisterRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("Tên đăng nhập đã tồn tại");
        }
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email đã được sử dụng");
        }

        String otp = generateOtp();
        PendingRegistration pending = new PendingRegistration(
                username,
                email,
                passwordEncoder.encode(request.getPassword()),
                request.getFullName().trim(),
                request.getPhone(),
                request.getAddress(),
                otp
        );

        emailService.sendOtpEmail(email, pending.fullName(), otp);
        savePendingRegistration(email, pending);
    }

    @Transactional
    public UserResponse verifyRegisterOtp(VerifyOtpRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        String key = otpKey(email);
        PendingRegistration pending = getPendingRegistration(key);

        if (pending == null) {
            throw new BadRequestException("Mã OTP đã hết hạn hoặc không tìm thấy yêu cầu đăng ký cho email này");
        }
        if (!pending.otp().equals(request.getOtp().trim())) {
            throw new BadRequestException("Mã OTP không chính xác");
        }

        if (userRepository.existsByUsername(pending.username())) {
            redisTemplate.delete(key);
            throw new DuplicateResourceException("Tên đăng nhập đã tồn tại");
        }
        if (userRepository.existsByEmail(email)) {
            redisTemplate.delete(key);
            throw new DuplicateResourceException("Email đã được sử dụng");
        }

        User user = User.builder()
                .username(pending.username())
                .email(pending.email())
                .passwordHash(pending.passwordHash())
                .fullName(pending.fullName())
                .phone(pending.phone())
                .address(pending.address())
                .role(UserRole.BUYER)
                .isActive(true)
                .build();

        User saved = userRepository.save(user);
        redisTemplate.delete(key);
        return UserResponse.from(saved);
    }

    public void resendRegisterOtp(ResendOtpRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        PendingRegistration existing = getPendingRegistration(otpKey(email));

        if (existing == null) {
            throw new BadRequestException("Không tìm thấy yêu cầu đăng ký hoặc mã OTP đã hết hạn, vui lòng đăng ký lại");
        }

        String newOtp = generateOtp();
        PendingRegistration updated = new PendingRegistration(
                existing.username(),
                existing.email(),
                existing.passwordHash(),
                existing.fullName(),
                existing.phone(),
                existing.address(),
                newOtp
        );

        emailService.sendOtpEmail(email, updated.fullName(), newOtp);
        savePendingRegistration(email, updated);
    }

    public UserResponse login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsernameOrEmail().trim(),
                        request.getPassword()
                )
        );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        User user = userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));

        return UserResponse.from(user);
    }

    public void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    public UserResponse getCurrentUser(CustomUserDetails userDetails) {
        User user = userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
        return UserResponse.from(user);
    }

    private String generateOtp() {
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }

    private String otpKey(String email) {
        return REGISTER_OTP_KEY_PREFIX + email;
    }

    private void savePendingRegistration(String email, PendingRegistration pending) {
        String json = objectMapper.writeValueAsString(pending);
        redisTemplate.opsForValue().set(otpKey(email), json, Duration.ofMinutes(OTP_EXPIRE_MINUTES));
    }

    private PendingRegistration getPendingRegistration(String key) {
        String json = redisTemplate.opsForValue().get(key);
        if (json == null || json.isBlank()) {
            return null;
        }
        return objectMapper.readValue(json, PendingRegistration.class);
    }

    private record PendingRegistration(
            String username,
            String email,
            String passwordHash,
            String fullName,
            String phone,
            String address,
            String otp
    ) {
    }
}
