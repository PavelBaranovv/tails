package ru.spbpu.tails.common.notification;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ru.spbpu.tails.common.dto.RegistrationApprovedEvent;

@Component
@RequiredArgsConstructor
@Slf4j
public class RabbitMQPublisher implements NotificationPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.routing-key}")
    private String routingKey;

    @Override
    public void publish(RegistrationApprovedEvent event) {
        log.info("Публикация события в RabbitMQ: exchange={}, routingKey={}, event={}",
                exchange, routingKey, event);
        rabbitTemplate.convertAndSend(exchange, routingKey, event);
    }
}