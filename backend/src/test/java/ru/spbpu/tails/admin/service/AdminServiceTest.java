package ru.spbpu.tails.admin.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ru.spbpu.tails.admin.dto.response.*;
import ru.spbpu.tails.admin.repository.AdminShelterRepository;
import ru.spbpu.tails.common.dto.RegistrationApprovedEvent;
import ru.spbpu.tails.common.entity.*;
import ru.spbpu.tails.common.notification.NotificationPublisher;
import ru.spbpu.tails.common.repository.ShelterRegistrationRequestRepository;
import ru.spbpu.tails.common.repository.ShelterRepository;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    private static final Long REQUEST_ID = 1L;
    private static final String EMAIL = "shelter@example.com";
    private static final LocalDateTime PROCESSED_AT = LocalDateTime.of(2026, 12, 2, 12, 0);

    @Mock
    private ShelterRegistrationRequestRepository registrationRequestRepository;

    @Mock
    private ShelterRepository shelterRepository;

    @Mock
    private AdminShelterRepository adminShelterRepository;

    @Mock
    private NotificationPublisher notificationPublisher;

    private AdminService adminService;
    private Clock clock;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(Instant.parse("2026-12-02T12:00:00Z"), ZoneOffset.UTC);

        adminService = new AdminService(registrationRequestRepository, shelterRepository, adminShelterRepository,
                clock, notificationPublisher);
    }

    @Test
    void getRegistrationRequests_shouldReturnPendingRequests() {
        ShelterRegistrationRequest request = createRequest();
        when(registrationRequestRepository.findAllByStatusOrderByCreatedAtAsc(RegistrationStatus.PENDING))
                .thenReturn(List.of(request));

        RegistrationRequestListResponse response = adminService.getRegistrationRequests();

        assertEquals(1, response.content().size());

        RegistrationRequestResponse result = response.content().get(0);
        assertEquals(REQUEST_ID, result.id());
        assertEquals("Shelter", result.shelterName());
        assertEquals("Central", result.district());
        assertEquals("Main street 1", result.address());
        assertEquals("John Doe", result.contactName());
        assertEquals("+123456789", result.phone());
        assertEquals(EMAIL, result.email());

        verify(registrationRequestRepository).findAllByStatusOrderByCreatedAtAsc(RegistrationStatus.PENDING);
    }

    @Test
    void getShelters_shouldReturnSheltersWithAvailableAnimalsCount() {
        ShelterResponse shelter = new ShelterResponse(
                1L,
                "Shelter",
                "+123456789",
                EMAIL,
                "Central",
                "Main street 1",
                5L
        );

        when(adminShelterRepository.findAllWithAnimalsCountByStatus(AnimalStatus.AVAILABLE)).thenReturn(List.of(shelter));

        ShelterListResponse response = adminService.getShelters();

        assertEquals(1, response.content().size());
        assertEquals(shelter, response.content().get(0));

        verify(adminShelterRepository).findAllWithAnimalsCountByStatus(AnimalStatus.AVAILABLE);
    }

    @Test
    void approveRegistration_shouldCreateShelterAndPublishEvent() {
        ShelterRegistrationRequest request = createRequest();

        when(registrationRequestRepository.findByIdForUpdate(REQUEST_ID)).thenReturn(Optional.of(request));
        when(shelterRepository.existsByEmailIgnoreCase(EMAIL)).thenReturn(false);

        ApproveRegistrationResponse response = adminService.approveRegistration(REQUEST_ID);

        assertEquals(REQUEST_ID, response.registrationRequestId());
        assertEquals(RegistrationStatus.APPROVED, response.status());
        assertEquals(RegistrationStatus.APPROVED, request.getStatus());
        assertEquals(PROCESSED_AT, request.getProcessedAt());

        ArgumentCaptor<Shelter> shelterCaptor = ArgumentCaptor.forClass(Shelter.class);

        verify(shelterRepository).save(shelterCaptor.capture());

        Shelter savedShelter = shelterCaptor.getValue();
        assertEquals("Shelter", savedShelter.getName());
        assertEquals(request.getDistrict(), savedShelter.getDistrict());
        assertEquals("Main street 1", savedShelter.getAddress());
        assertEquals("+123456789", savedShelter.getPhone());
        assertEquals(EMAIL, savedShelter.getEmail());
        assertEquals("encoded-password", savedShelter.getPasswordHash());
        assertEquals(ShelterStatus.ACTIVE, savedShelter.getStatus());

        ArgumentCaptor<RegistrationApprovedEvent> eventCaptor = ArgumentCaptor.forClass(RegistrationApprovedEvent.class);

        verify(notificationPublisher).publish(eventCaptor.capture());

        RegistrationApprovedEvent event = eventCaptor.getValue();
        assertEquals(REQUEST_ID, event.getRegistrationRequestId());
        assertEquals("Shelter", event.getShelterName());
        assertEquals("John Doe", event.getApplicantFullName());
        assertEquals(EMAIL, event.getApplicantEmail());
        assertEquals(PROCESSED_AT, event.getProcessedAt());
    }

    @Test
    void approveRegistration_shouldThrowBadRequestWhenIdIsNull() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> adminService.approveRegistration(null));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(registrationRequestRepository, shelterRepository, notificationPublisher);
    }

    @Test
    void approveRegistration_shouldThrowBadRequestWhenIdIsNotPositive() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> adminService.approveRegistration(0L));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(registrationRequestRepository, shelterRepository, notificationPublisher);
    }

    @Test
    void approveRegistration_shouldThrowNotFoundWhenRequestDoesNotExist() {
        when(registrationRequestRepository.findByIdForUpdate(REQUEST_ID)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> adminService.approveRegistration(REQUEST_ID));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verifyNoInteractions(shelterRepository, notificationPublisher);
    }

    @Test
    void approveRegistration_shouldThrowConflictWhenRequestIsAlreadyProcessed() {
        ShelterRegistrationRequest request = createRequest();
        request.setStatus(RegistrationStatus.APPROVED);

        when(registrationRequestRepository.findByIdForUpdate(REQUEST_ID)).thenReturn(Optional.of(request));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> adminService.approveRegistration(REQUEST_ID));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verifyNoInteractions(shelterRepository, notificationPublisher);
    }

    @Test
    void approveRegistration_shouldThrowConflictWhenShelterEmailAlreadyExists() {
        ShelterRegistrationRequest request = createRequest();

        when(registrationRequestRepository.findByIdForUpdate(REQUEST_ID)).thenReturn(Optional.of(request));
        when(shelterRepository.existsByEmailIgnoreCase(EMAIL)).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> adminService.approveRegistration(REQUEST_ID));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(shelterRepository, never()).save(any(Shelter.class));
        verifyNoInteractions(notificationPublisher);
    }

    @Test
    void rejectRegistration_shouldUpdateRequestStatusAndProcessedAt() {
        ShelterRegistrationRequest request = createRequest();

        when(registrationRequestRepository.findByIdForUpdate(REQUEST_ID)).thenReturn(Optional.of(request));

        assertDoesNotThrow(() -> adminService.rejectRegistration(REQUEST_ID));

        assertEquals(RegistrationStatus.REJECTED, request.getStatus());
        assertEquals(PROCESSED_AT, request.getProcessedAt());

        verify(registrationRequestRepository).findByIdForUpdate(REQUEST_ID);
        verifyNoInteractions(shelterRepository, notificationPublisher);
    }

    @Test
    void rejectRegistration_shouldThrowBadRequestWhenIdIsNull() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> adminService.rejectRegistration(null));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(registrationRequestRepository);
    }

    @Test
    void rejectRegistration_shouldThrowBadRequestWhenIdIsNotPositive() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> adminService.rejectRegistration(0L));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(registrationRequestRepository);
    }

    @Test
    void rejectRegistration_shouldThrowNotFoundWhenRequestDoesNotExist() {
        when(registrationRequestRepository.findByIdForUpdate(REQUEST_ID)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> adminService.rejectRegistration(REQUEST_ID));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void rejectRegistration_shouldThrowConflictWhenRequestIsAlreadyProcessed() {
        ShelterRegistrationRequest request = createRequest();
        request.setStatus(RegistrationStatus.REJECTED);

        when(registrationRequestRepository.findByIdForUpdate(REQUEST_ID)).thenReturn(Optional.of(request));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> adminService.rejectRegistration(REQUEST_ID));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertNull(request.getProcessedAt());
    }

    private ShelterRegistrationRequest createRequest() {
        District district = new District();
        district.setId((short) 1);
        district.setName("Central");

        ShelterRegistrationRequest request = new ShelterRegistrationRequest();
        request.setId(REQUEST_ID);
        request.setName("Shelter");
        request.setDistrict(district);
        request.setAddress("Main street 1");
        request.setFullName("John Doe");
        request.setPhone("+123456789");
        request.setEmail(EMAIL);
        request.setPasswordHash("encoded-password");
        request.setStatus(RegistrationStatus.PENDING);

        return request;
    }
}
