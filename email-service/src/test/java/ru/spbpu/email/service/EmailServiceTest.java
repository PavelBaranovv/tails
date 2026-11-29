package ru.spbpu.email.service;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import ru.spbpu.email.dto.RegistrationApprovedEvent;

import java.time.LocalDateTime;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    private EmailService emailService;

    @BeforeEach
    void setUp() {
        emailService = new EmailService(mailSender);
        ReflectionTestUtils.setField(emailService, "fromEmail", "noreply@tails.ru");
    }

    private RegistrationApprovedEvent sampleEvent() {
        return new RegistrationApprovedEvent(
                42L,
                "Добрые лапы",
                "Иван Иванов",
                "ivan@example.com",
                LocalDateTime.of(2026, 11, 26, 12, 0)
        );
    }

    @Test
    void sendRegistrationApprovedEmail_sendsMessageToCorrectRecipient() throws Exception {
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);

        emailService.sendRegistrationApprovedEmail(sampleEvent());

        verify(mailSender).send(message);
    }

    @Test
    void sendRegistrationApprovedEmail_setsCorrectSubjectAndRecipient() throws Exception {
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);

        emailService.sendRegistrationApprovedEmail(sampleEvent());

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());

        MimeMessage sent = captor.getValue();
        assertThat(sent.getSubject())
                .contains("Добрые лапы")
                .contains("подтверждена");
        assertThat(sent.getRecipients(jakarta.mail.Message.RecipientType.TO)[0].toString())
                .isEqualTo("ivan@example.com");
    }

    @Test
    void sendRegistrationApprovedEmail_propagatesMailException() {
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);
        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(MimeMessage.class));

        assertThatThrownBy(() ->
                emailService.sendRegistrationApprovedEmail(sampleEvent())
        ).isInstanceOf(MailSendException.class);

        verify(mailSender).send(any(MimeMessage.class));
    }
}