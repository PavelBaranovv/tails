package ru.spbpu.tails.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegistrationApprovedEvent {
    private Long registrationRequestId;
    private String shelterName;
    private String applicantFullName;
    private String applicantEmail;
    private LocalDateTime processedAt;
}