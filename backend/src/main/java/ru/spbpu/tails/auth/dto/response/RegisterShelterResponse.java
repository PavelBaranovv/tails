package ru.spbpu.tails.auth.dto.response;

import ru.spbpu.tails.common.entity.RegistrationStatus;

public record RegisterShelterResponse(
        Long registrationRequestId,
        RegistrationStatus status
) {
}