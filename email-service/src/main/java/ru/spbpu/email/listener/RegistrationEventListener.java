package ru.spbpu.email.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import ru.spbpu.email.dto.RegistrationApprovedEvent;
import ru.spbpu.email.service.EmailService;

@Component
@RequiredArgsConstructor
@Slf4j
public class RegistrationEventListener {

    private final EmailService emailService;

    @RabbitListener(queues = "${app.rabbitmq.queue}")
    public void onRegistrationApproved(RegistrationApprovedEvent event) {
        log.info("Получено событие: {}", event);
        emailService.sendRegistrationApprovedEmail(event);
    }
}