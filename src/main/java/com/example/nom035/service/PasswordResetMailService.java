package com.example.nom035.service;

import java.time.format.DateTimeFormatter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class PasswordResetMailService {
    private static final Logger logger = LoggerFactory.getLogger(PasswordResetMailService.class);
    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final JavaMailSender mailSender;
    private final boolean enabled;
    private final String frontendUrl;
    private final String from;

    public PasswordResetMailService(
            JavaMailSender mailSender,
            @Value("${app.password-reset.mail.enabled:false}") boolean enabled,
            @Value("${app.password-reset.frontend-url:http://localhost:3000}") String frontendUrl,
            @Value("${app.password-reset.mail-from:no-reply@nom035.local}") String from) {
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.frontendUrl = frontendUrl;
        this.from = from;
    }

    public void ensureAvailable() {
        if (!enabled) {
            throw new PasswordResetDeliveryUnavailableException(
                    "La recuperación por correo no está configurada");
        }
    }

    @Async
    public void sendResetLink(String email, String rawToken, java.time.LocalDateTime expiresAt) {
        String resetUrl = frontendUrl.replaceAll("/$", "")
                + "/login#reset-token=" + rawToken;
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("Recuperación de contraseña NOM-035");
        message.setText("""
                Se solicitó restablecer la contraseña de tu cuenta NOM-035.

                Usa este enlace de un solo uso antes del %s:
                %s

                Si no solicitaste este cambio, ignora este mensaje.
                """.formatted(expiresAt.format(DISPLAY_FORMAT), resetUrl));
        try {
            mailSender.send(message);
        } catch (MailException ex) {
            logger.error("No fue posible enviar un correo de recuperación; mailEnabled=true", ex);
        }
    }
}
