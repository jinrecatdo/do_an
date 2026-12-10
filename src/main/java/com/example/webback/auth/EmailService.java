package com.example.webback.auth;

import com.example.webback.common.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    public void sendOtpEmail(String toEmail, String fullName, String otp) {
        if (fromEmail == null || fromEmail.isBlank() || mailPassword == null || mailPassword.isBlank()) {
            throw new BadRequestException("Chưa cấu hình spring.mail.username hoặc spring.mail.password trong application.properties");
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(toEmail);
        message.setSubject("Mã OTP xác thực đăng ký tài khoản");
        message.setText(
                "Xin chào " + fullName + ",\n\n"
                + "Mã OTP xác thực đăng ký tài khoản của bạn là: " + otp + "\n"
                + "Mã có hiệu lực trong 5 phút. Vui lòng không chia sẻ mã này cho người khác.\n\n"
                + "Trân trọng."
        );
        try {
            mailSender.send(message);
            System.out.println("Gui email OTP thanh cong!");
        } catch (org.springframework.mail.MailException e) {
            e.printStackTrace();
            throw e;
        }
    }
}
