package com.example.webback.auth;

import com.example.webback.common.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EmailService {

    private static final String RESEND_API_URL = "https://api.resend.com/emails";

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Value("${resend.api-key:}")
    private String apiKey;

    @Value("${resend.from-email:}")
    private String fromEmail;

    public void sendOtpEmail(String toEmail, String fullName, String otp) {
        if (apiKey == null || apiKey.isBlank() || fromEmail == null || fromEmail.isBlank()) {
            throw new BadRequestException("Chưa cấu hình resend.api-key hoặc resend.from-email trong application.properties");
        }

        String textBody = "Xin chào " + fullName + ",\n\n"
                + "Mã OTP xác thực đăng ký tài khoản của bạn là: " + otp + "\n"
                + "Mã có hiệu lực trong 5 phút. Vui lòng không chia sẻ mã này cho người khác.\n\n"
                + "Trân trọng.";

        Map<String, Object> payload = Map.of(
                "from", fromEmail.trim(),
                "to", List.of(toEmail),
                "subject", "Mã OTP xác thực đăng ký tài khoản",
                "text", textBody
        );

        try {
            String jsonBody = objectMapper.writeValueAsString(payload);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(RESEND_API_URL))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + apiKey.trim())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BadRequestException("Gửi email OTP qua Resend thất bại (" + response.statusCode() + "): " + response.body());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BadRequestException("Gửi email OTP bị gián đoạn");
        } catch (IOException e) {
            throw new BadRequestException("Không thể kết nối tới Resend API: " + e.getMessage());
        }
    }
}
