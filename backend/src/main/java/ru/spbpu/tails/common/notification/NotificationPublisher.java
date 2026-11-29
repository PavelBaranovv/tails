package ru.spbpu.tails.common.notification;

import ru.spbpu.tails.common.dto.RegistrationApprovedEvent;

public interface NotificationPublisher {
    void publish(RegistrationApprovedEvent event);
}
