package ru.spbpu.tails.admin.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.spbpu.tails.admin.dto.response.ApproveRegistrationResponse;
import ru.spbpu.tails.admin.dto.response.RegistrationRequestListResponse;
import ru.spbpu.tails.admin.dto.response.RegistrationRequestResponse;
import ru.spbpu.tails.admin.dto.response.ShelterListResponse;
import ru.spbpu.tails.admin.repository.AdminShelterRepository;
import ru.spbpu.tails.common.dto.RegistrationApprovedEvent;
import ru.spbpu.tails.common.entity.AnimalStatus;
import ru.spbpu.tails.common.entity.RegistrationStatus;
import ru.spbpu.tails.common.entity.Shelter;
import ru.spbpu.tails.common.entity.ShelterRegistrationRequest;
import ru.spbpu.tails.common.entity.ShelterStatus;
import ru.spbpu.tails.common.notification.NotificationPublisher;
import ru.spbpu.tails.common.repository.ShelterRegistrationRequestRepository;
import ru.spbpu.tails.common.repository.ShelterRepository;

@Service
public class AdminService {

    private final ShelterRegistrationRequestRepository registrationRequestRepository;
    private final ShelterRepository shelterRepository;
    private final AdminShelterRepository adminShelterRepository;
    private final Clock clock;
    private final NotificationPublisher notificationPublisher;

    public AdminService(
            ShelterRegistrationRequestRepository registrationRequestRepository,
            ShelterRepository shelterRepository,
            AdminShelterRepository adminShelterRepository,
            Clock clock,
            NotificationPublisher notificationPublisher) {
        this.registrationRequestRepository = registrationRequestRepository;
        this.shelterRepository = shelterRepository;
        this.adminShelterRepository = adminShelterRepository;
        this.clock = clock;
        this.notificationPublisher = notificationPublisher;
    }

    @Transactional(readOnly = true)
    public RegistrationRequestListResponse getRegistrationRequests() {
        List<RegistrationRequestResponse> requests = registrationRequestRepository
                .findAllByStatusOrderByCreatedAtAsc(RegistrationStatus.PENDING)
                .stream()
                .map(this::toResponse)
                .toList();

        return new RegistrationRequestListResponse(requests);
    }

    @Transactional(readOnly = true)
    public ShelterListResponse getShelters() {
        return new ShelterListResponse(
                adminShelterRepository.findAllWithAnimalsCountByStatus(
                        AnimalStatus.AVAILABLE));
    }

    @Transactional
    public ApproveRegistrationResponse approveRegistration(Long registrationRequestId) {
        if (registrationRequestId == null || registrationRequestId < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "registrationRequestId must be a positive number");
        }

        ShelterRegistrationRequest request = registrationRequestRepository
                .findByIdForUpdate(registrationRequestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Registration request not found"));

        if (request.getStatus() != RegistrationStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Registration request has already been processed");
        }
        if (shelterRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A shelter with this email already exists");
        }

        Shelter shelter = new Shelter();
        shelter.setName(request.getName());
        shelter.setDistrict(request.getDistrict());
        shelter.setAddress(request.getAddress());
        shelter.setPhone(request.getPhone());
        shelter.setEmail(request.getEmail());
        shelter.setPasswordHash(request.getPasswordHash());
        shelter.setStatus(ShelterStatus.ACTIVE);
        shelterRepository.save(shelter);

        request.setStatus(RegistrationStatus.APPROVED);
        LocalDateTime processedAt = LocalDateTime.now(clock);
        request.setProcessedAt(processedAt);

        // 📨 Публикуем событие в RabbitMQ для отправки email-уведомления
        RegistrationApprovedEvent event = new RegistrationApprovedEvent(
                request.getId(),
                request.getName(),
                request.getFullName(),
                request.getEmail(),
                processedAt
        );
        notificationPublisher.publish(event);

        return new ApproveRegistrationResponse(request.getId(), request.getStatus());
    }

    @Transactional
    public void rejectRegistration(Long registrationRequestId) {
        if (registrationRequestId == null || registrationRequestId < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "registrationRequestId must be a positive number");
        }

        ShelterRegistrationRequest request = registrationRequestRepository
                .findByIdForUpdate(registrationRequestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Registration request not found"));

        if (request.getStatus() != RegistrationStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Registration request has already been processed");
        }

        request.setStatus(RegistrationStatus.REJECTED);
        request.setProcessedAt(LocalDateTime.now(clock));
    }

    private RegistrationRequestResponse toResponse(ShelterRegistrationRequest request) {
        return new RegistrationRequestResponse(
                request.getId(),
                request.getName(),
                request.getDistrict().getName(),
                request.getAddress(),
                request.getFullName(),
                request.getPhone(),
                request.getEmail());
    }
}