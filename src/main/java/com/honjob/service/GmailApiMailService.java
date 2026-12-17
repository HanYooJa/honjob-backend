package com.honjob.service;

import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Properties;

@Service
@Profile("prod")
public class GmailApiMailService {

    private final RestClient restClient;

    @Value("${gmail.api.client-id}")
    private String clientId;

    @Value("${gmail.api.client-secret}")
    private String clientSecret;

    @Value("${gmail.api.refresh-token}")
    private String refreshToken;

    @Value("${gmail.api.sender-email}")
    private String senderEmail;

    public GmailApiMailService() {
        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    private String getAccessToken() {

        MultiValueMap<String, String> body =
                new LinkedMultiValueMap<>();

        body.add("client_id", clientId);
        body.add("client_secret", clientSecret);
        body.add("refresh_token", refreshToken);
        body.add("grant_type", "refresh_token");

        Map<?, ?> response = restClient.post()
                .uri("https://oauth2.googleapis.com/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(body)
                .retrieve()
                .body(Map.class);

        if (response == null
                || !(response.get("access_token") instanceof String token)
                || token.isBlank()) {
            throw new IllegalStateException(
                    "Gmail Access Token 발급 실패");
        }

        return token;
    }

    public void sendEmail(String email, String subject, String text) {

        try {
            String accessToken = getAccessToken();

            Session session = Session.getInstance(new Properties());

            MimeMessage message = new MimeMessage(session);

            message.setFrom(new InternetAddress(
                    senderEmail, "HonJob", StandardCharsets.UTF_8.name()));

            message.setRecipient(
                    MimeMessage.RecipientType.TO,
                    new InternetAddress(email, true));

            message.setSubject(subject, StandardCharsets.UTF_8.name());
            message.setText(text, StandardCharsets.UTF_8.name());

            ByteArrayOutputStream buffer =
                    new ByteArrayOutputStream();

            message.writeTo(buffer);

            String raw = Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(buffer.toByteArray());

            restClient.post()
                    .uri("https://gmail.googleapis.com/gmail/v1/users/me/messages/send")
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("raw", raw))
                    .retrieve()
                    .toBodilessEntity();

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gmail API 이메일 발송 실패");
        }
    }
}