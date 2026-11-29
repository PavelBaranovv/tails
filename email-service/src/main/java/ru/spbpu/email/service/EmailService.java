package ru.spbpu.email.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import ru.spbpu.email.dto.RegistrationApprovedEvent;

import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.email.from}")
    private String fromEmail;

    public void sendRegistrationApprovedEmail(RegistrationApprovedEvent event) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(event.getApplicantEmail());
            helper.setSubject("Регистрация приюта \"" + event.getShelterName() + "\" подтверждена");

            String html = buildHtml(event);
            helper.setText(html, true);

            mailSender.send(message);
            log.info("Email отправлен на {}", event.getApplicantEmail());
        } catch (MessagingException e) {
            log.error("Не удалось отправить email на {}: {}",
                    event.getApplicantEmail(), e.getMessage(), e);
            throw new RuntimeException("Email send failed", e);
        }
    }

    private String buildHtml(RegistrationApprovedEvent event) {
        String processedAt = event.getProcessedAt()
                .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));

        return """
                <html>
                <body style="font-family: Arial, sans-serif; line-height: 1.6;">
                    <h2>Здравствуйте, %s!</h2>
                    <p>Ваша заявка на регистрацию приюта <strong>"%s"</strong> была одобрена администратором.</p>
                    <p>Теперь вы можете войти в систему и начать работу с личным кабинетом приюта.</p>
                    <p><em>Дата подтверждения: %s</em></p>
                    <hr>
                    <p style="color: #888; font-size: 12px;">
                        Это автоматическое уведомление, не отвечайте на него.
                    </p>
                </body>
                </html>
                """.formatted(
                event.getApplicantFullName(),
                event.getShelterName(),
                processedAt
        );
    }
}