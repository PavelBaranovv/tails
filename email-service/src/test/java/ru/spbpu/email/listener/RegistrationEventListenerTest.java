package ru.spbpu.email.listener;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.spbpu.email.dto.RegistrationApprovedEvent;
import ru.spbpu.email.listener.RegistrationEventListener;
import ru.spbpu.email.service.EmailService;

import java.time.LocalDateTime;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationEventListenerTest {

    @Mock
    private EmailService emailService;

    @InjectMocks
    private RegistrationEventListener listener;

    @Test
    void onRegistrationApproved_delegatesToEmailService() {
        RegistrationApprovedEvent event = new RegistrationApprovedEvent(
                1L, "Шelter", "Name", "e@x.com", LocalDateTime.now()
        );

        listener.onRegistrationApproved(event);

        verify(emailService, times(1))
                .sendRegistrationApprovedEmail(event);
    }

    @Test
    void onRegistrationApproved_doesNotSwallowException() {
        RegistrationApprovedEvent event = new RegistrationApprovedEvent(
                1L, "Ш", "Ф", "e@x.com", LocalDateTime.now()
        );
        doThrow(new RuntimeException("boom")).when(emailService)
                .sendRegistrationApprovedEmail(event);

        // Исключение должно проброситься наружу — RabbitMQ тогда
        // сможет решить, что делать с сообщением (retry / dead-letter)
        org.junit.jupiter.api.Assertions.assertThrows(
                RuntimeException.class,
                () -> listener.onRegistrationApproved(event)
        );
    }
}
