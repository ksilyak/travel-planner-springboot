package com.example.travelplanner.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String fromEmail;

    @Value("${app.base-url}")
    private String baseUrl;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendVerificationEmail(String toEmail, String token) {
        String verificationLink = baseUrl + "/api/v1/auth/verify-email?token=" + token;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(toEmail);
        message.setSubject("Verify your Travel Planner account");
        message.setText(
                "Hi!\n\n"
                        + "Thanks for registering in Travel Planner.\n"
                        + "Please click the link below to verify your email address:\n\n"
                        + verificationLink + "\n\n"
                        + "This link will expire in 24 hours.\n"
                        + "If you didn't create this account, you can safely ignore this email."
        );

        mailSender.send(message);
    }

    public void sendEmailChangeVerification(String toEmail, String token) {
        String verificationLink = baseUrl + "/api/v1/auth/confirm-email-change?token=" + token;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(toEmail);
        message.setSubject("Confirm your new email address - Travel Planner");
        message.setText(
                "Hi!\n\n"
                        + "We received a request to change the email address on your Travel Planner account.\n"
                        + "Please click the link below to confirm this new email address:\n\n"
                        + verificationLink + "\n\n"
                        + "This link will expire in 24 hours.\n"
                        + "If you didn't request this change, you can safely ignore this email."
        );

        mailSender.send(message);
    }
}