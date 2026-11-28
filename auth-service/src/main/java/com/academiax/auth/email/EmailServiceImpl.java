package com.academiax.auth.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailServiceImpl.class);

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    @Value("${spring.mail.username:noreply@academiax.edu}")
    private String fromEmail;

    @Override
    public void sendVerificationEmail(String toEmail, String token) {
        String verificationUrl = frontendUrl + "/verify-email?token=" + token;
        String subject = "Verify Your AcademiaX Email Address";
        String body = "Welcome to AcademiaX Digital Learning!\n\nPlease click the link below to verify your email address:\n"
                + verificationUrl + "\n\nIf you did not request this, please ignore this email.";

        sendEmailOrLog(toEmail, subject, body);
    }

    @Override
    public void sendPasswordResetEmail(String toEmail, String token) {
        String resetUrl = frontendUrl + "/reset-password?token=" + token;
        String subject = "Reset Your AcademiaX Password";
        String body = "You requested a password reset for your AcademiaX account.\n\nPlease click the link below to reset your password:\n"
                + resetUrl + "\n\nThis token will expire in 1 hour.\nIf you did not request this reset, please ignore this message.";

        sendEmailOrLog(toEmail, subject, body);
    }

    private void sendEmailOrLog(String toEmail, String subject, String body) {
        if (mailSender != null) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(fromEmail);
                message.setTo(toEmail);
                message.setSubject(subject);
                message.setText(body);
                mailSender.send(message);
                logger.info("Email sent successfully to {}", toEmail);
                return;
            } catch (Exception e) {
                logger.warn("Could not send email via SMTP, falling back to log notification: {}", e.getMessage());
            }
        }
        logger.info("[EMAIL NOTIFICATION SIMULATION]\nTo: {}\nSubject: {}\nBody:\n{}\n", toEmail, subject, body);
    }
}
