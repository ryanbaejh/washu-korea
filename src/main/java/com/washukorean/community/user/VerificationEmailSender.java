package com.washukorean.community.user;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class VerificationEmailSender {

    private final JavaMailSender mailSender;

    public VerificationEmailSender(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendVerificationCode(String email, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("no-reply@example.com");
        message.setTo(email);
        message.setSubject("Verify your email");
        message.setText("Your WashU email verification code is " + code + ".\n\n"
                + "Enter it on the signup form to create your WashU Korean Community account. It expires in 10 minutes.");
        mailSender.send(message);
    }
}