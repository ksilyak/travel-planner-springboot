package com.example.travelplanner.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Service
public class EmailService {

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Value("${app.brevo.api-key:}")
    private String brevoApiKey;

    @Value("${app.mail.from}")
    private String fromEmail;

    @Value("${app.base-url}")
    private String baseUrl;

    public void sendVerificationEmail(String toEmail, String token) {
        String verificationLink = baseUrl + "/api/v1/auth/verify-email?token=" + token;
        String text = "Hi!\n\n"
                + "Thanks for registering in Travel Planner.\n"
                + "Please click the link below to verify your email address:\n\n"
                + verificationLink + "\n\n"
                + "This link will expire in 24 hours.\n"
                + "If you didn't create this account, you can safely ignore this email.";

        sendViaBrevoApi(toEmail, "Verify your Travel Planner account", text);
    }

    public void sendEmailChangeVerification(String toEmail, String token) {
        String verificationLink = baseUrl + "/api/v1/auth/confirm-email-change?token=" + token;
        String text = "Hi!\n\n"
                + "We received a request to change the email address on your Travel Planner account.\n"
                + "Please click the link below to confirm this new email address:\n\n"
                + verificationLink + "\n\n"
                + "This link will expire in 24 hours.\n"
                + "If you didn't request this change, you can safely ignore this email.";

        sendViaBrevoApi(toEmail, "Confirm your new email address - Travel Planner", text);
    }

    private void sendViaBrevoApi(String toEmail, String subject, String textContent) {
        if (brevoApiKey == null || brevoApiKey.isBlank()) {
            throw new IllegalStateException("BREVO_API_KEY is not configured");
        }

        String payload = "{"
                + "\"sender\":{\"email\":" + jsonEscape(fromEmail) + "},"
                + "\"to\":[{\"email\":" + jsonEscape(toEmail) + "}],"
                + "\"subject\":" + jsonEscape(subject) + ","
                + "\"textContent\":" + jsonEscape(textContent)
                + "}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.brevo.com/v3/smtp/email"))
                .timeout(Duration.ofSeconds(15))
                .header("accept", "application/json")
                .header("api-key", brevoApiKey)
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RuntimeException("Brevo API error (" + response.statusCode() + "): " + response.body());
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to send email via Brevo API", e);
        }
    }

    private String jsonEscape(String value) {
        if (value == null) {
            return "null";
        }
        String escaped = value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
        return "\"" + escaped + "\"";
    }
}