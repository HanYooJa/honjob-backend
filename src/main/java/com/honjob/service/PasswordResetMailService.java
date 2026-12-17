package com.honjob.service;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class PasswordResetMailService {

    private final JavaMailSender mailSender;
    private final ObjectProvider<GmailApiMailService> gmailApiMailService;

    @Value("${spring.mail.username:}")
    private String senderEmail;

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    public PasswordResetMailService(
            JavaMailSender mailSender,
            ObjectProvider<GmailApiMailService> gmailApiMailService) {

        this.mailSender = mailSender;
        this.gmailApiMailService = gmailApiMailService;
    }

    public void sendResetEmail(String email, String token) {

        String resetLink = frontendUrl
                + "/reset-password?token=" + token;

        String subject = "[HonJob] 비밀번호 재설정 안내";

        String text =
                "안녕하세요. HonJob입니다.\n\n"
                        + "아래 링크를 클릭하여 비밀번호를 재설정해주세요.\n\n"
                        + resetLink + "\n\n"
                        + "해당 링크는 30분 동안 유효하며 한 번만 사용할 수 있습니다.\n"
                        + "본인이 요청하지 않았다면 이 이메일을 무시해주세요.\n\n"
                        + "감사합니다.\n"
                        + "HonJob 드림";

        GmailApiMailService gmailService =
                gmailApiMailService.getIfAvailable();

        if (gmailService != null) {
            gmailService.sendEmail(email, subject, text);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(email);
        message.setSubject(subject);
        message.setText(text);

        mailSender.send(message);
    }
}