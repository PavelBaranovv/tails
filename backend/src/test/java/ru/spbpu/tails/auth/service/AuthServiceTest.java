package ru.spbpu.tails.auth.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import ru.spbpu.tails.auth.dto.request.LoginRequest;
import ru.spbpu.tails.auth.dto.request.RegisterShelterRequest;
import ru.spbpu.tails.auth.dto.response.LoginResponse;
import ru.spbpu.tails.auth.dto.response.RegisterShelterResponse;
import ru.spbpu.tails.auth.exception.InvalidCredentialsException;
import ru.spbpu.tails.common.entity.Admin;
import ru.spbpu.tails.common.entity.District;
import ru.spbpu.tails.common.entity.RegistrationStatus;
import ru.spbpu.tails.common.entity.Shelter;
import ru.spbpu.tails.common.entity.ShelterRegistrationRequest;
import ru.spbpu.tails.common.entity.ShelterStatus;
import ru.spbpu.tails.common.repository.AdminRepository;
import ru.spbpu.tails.common.repository.DistrictRepository;
import ru.spbpu.tails.common.repository.ShelterRegistrationRequestRepository;
import ru.spbpu.tails.common.repository.ShelterRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String EMAIL = "shelter@tails.local";
    private static final String PASSWORD = "password123";

    @Mock
    private ShelterRepository shelterRepository;

    @Mock
    private ShelterRegistrationRequestRepository registrationRequestRepository;

    @Mock
    private DistrictRepository districtRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AdminRepository adminRepository;

    @InjectMocks
    private AuthService authService;

    private Shelter activeShelter() {
        Shelter shelter = new Shelter();
        shelter.setId(1L);
        shelter.setEmail(EMAIL);
        shelter.setPasswordHash("hash");
        shelter.setStatus(ShelterStatus.ACTIVE);
        return shelter;
    }

    private RegisterShelterRequest validRegistrationRequest() {
        return new RegisterShelterRequest(
                "Приют Лапа",
                "Центральный",
                "Главная улица, 10",
                "Иван Иванов",
                "+79998887766",
                EMAIL,
                PASSWORD
        );
    }

    @Test
    void login_shouldReturnTokenWhenShelterIsActive() {
        Shelter shelter = activeShelter();
        when(shelterRepository.findByEmail(EMAIL)).thenReturn(Optional.of(shelter));
        when(passwordEncoder.matches(PASSWORD, "hash")).thenReturn(true);
        when(jwtService.generateToken(1L, EMAIL, "SHELTER")).thenReturn("jwt-token");

        LoginResponse response = authService.login(new LoginRequest(EMAIL, PASSWORD));

        assertEquals("jwt-token", response.token());
        verify(jwtService).generateToken(1L, EMAIL, "SHELTER");
        verifyNoInteractions(adminRepository);
    }

    @Test
    void login_shouldReturnTokenWhenAdminCredentialsAreCorrect() {
        Admin admin = new Admin();
        admin.setId(2L);
        admin.setEmail("admin@tails.local");
        admin.setPasswordHash("admin-hash");

        when(shelterRepository.findByEmail("admin@tails.local")).thenReturn(Optional.empty());
        when(adminRepository.findByEmail("admin@tails.local")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches(PASSWORD, "admin-hash")).thenReturn(true);
        when(jwtService.generateToken(2L, "admin@tails.local", "ADMIN"))
                .thenReturn("admin-jwt-token");

        LoginResponse response = authService.login(
                new LoginRequest("admin@tails.local", PASSWORD));

        assertEquals("admin-jwt-token", response.token());
        verify(jwtService).generateToken(2L, "admin@tails.local", "ADMIN");
    }

    @Test
    void login_shouldRejectWhenPasswordIsWrong() {
        Shelter shelter = activeShelter();
        when(shelterRepository.findByEmail(EMAIL)).thenReturn(Optional.of(shelter));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest(EMAIL, "wrong")));

        verifyNoInteractions(jwtService, adminRepository);
    }

    @Test
    void login_shouldRejectWhenShelterAndAdminAreNotFound() {
        when(shelterRepository.findByEmail("none@tails.local")).thenReturn(Optional.empty());
        when(adminRepository.findByEmail("none@tails.local")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest("none@tails.local", PASSWORD)));

        verifyNoInteractions(passwordEncoder, jwtService);
    }

    @Test
    void login_shouldRejectWhenAdminPasswordIsWrong() {
        Admin admin = new Admin();
        admin.setId(2L);
        admin.setEmail("admin@tails.local");
        admin.setPasswordHash("admin-hash");

        when(shelterRepository.findByEmail("admin@tails.local")).thenReturn(Optional.empty());
        when(adminRepository.findByEmail("admin@tails.local")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("wrong", "admin-hash")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest("admin@tails.local", "wrong")));

        verifyNoInteractions(jwtService);
    }

    @Test
    void login_shouldRejectWhenShelterIsNotActive() {
        Shelter shelter = activeShelter();
        shelter.setStatus(ShelterStatus.PENDING);
        when(shelterRepository.findByEmail(EMAIL)).thenReturn(Optional.of(shelter));
        when(passwordEncoder.matches(PASSWORD, "hash")).thenReturn(true);

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest(EMAIL, PASSWORD)));

        verifyNoInteractions(jwtService, adminRepository);
    }

    @Test
    void createRegistrationRequest_shouldSaveRequestAndReturnResponse() {
        RegisterShelterRequest request = new RegisterShelterRequest(
                "  Приют Лапа  ",
                "  Центральный  ",
                "  Главная улица, 10  ",
                "  Иван Иванов  ",
                "  +79998887766  ",
                "  SHELTER@TAILS.LOCAL  ",
                PASSWORD
        );

        District district = new District();
        district.setName("Центральный");

        when(shelterRepository.existsByEmailIgnoreCase(EMAIL)).thenReturn(false);
        when(registrationRequestRepository.existsByEmailIgnoreCaseAndStatus(
                EMAIL, RegistrationStatus.PENDING)).thenReturn(false);
        when(districtRepository.findByNameIgnoreCase("Центральный"))
                .thenReturn(Optional.of(district));
        when(passwordEncoder.encode(PASSWORD)).thenReturn("encoded-password");
        when(registrationRequestRepository.save(any(ShelterRegistrationRequest.class)))
                .thenAnswer(invocation -> {
                    ShelterRegistrationRequest saved = invocation.getArgument(0);
                    saved.setId(42L);
                    return saved;
                });

        RegisterShelterResponse response = authService.createRegistrationRequest(request);

        assertEquals(42L, response.registrationRequestId());
        assertEquals(RegistrationStatus.PENDING, response.status());

        ArgumentCaptor<ShelterRegistrationRequest> captor =
                ArgumentCaptor.forClass(ShelterRegistrationRequest.class);

        verify(registrationRequestRepository).save(captor.capture());

        ShelterRegistrationRequest saved = captor.getValue();

        assertEquals("Приют Лапа", saved.getName());
        assertSame(district, saved.getDistrict());
        assertEquals("Главная улица, 10", saved.getAddress());
        assertEquals("Иван Иванов", saved.getFullName());
        assertEquals("+79998887766", saved.getPhone());
        assertEquals(EMAIL, saved.getEmail());
        assertEquals("encoded-password", saved.getPasswordHash());
        assertEquals(RegistrationStatus.PENDING, saved.getStatus());

        verify(passwordEncoder).encode(PASSWORD);
    }

    @Test
    void createRegistrationRequest_shouldRejectExistingShelterEmail() {
        when(shelterRepository.existsByEmailIgnoreCase(EMAIL)).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> authService.createRegistrationRequest(validRegistrationRequest()));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verifyNoInteractions(districtRepository, passwordEncoder);
        verify(registrationRequestRepository, never()).save(any());
    }

    @Test
    void createRegistrationRequest_shouldRejectPendingRegistrationEmail() {
        when(shelterRepository.existsByEmailIgnoreCase(EMAIL)).thenReturn(false);
        when(registrationRequestRepository.existsByEmailIgnoreCaseAndStatus(
                EMAIL, RegistrationStatus.PENDING)).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> authService.createRegistrationRequest(validRegistrationRequest()));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verifyNoInteractions(districtRepository, passwordEncoder);
        verify(registrationRequestRepository, never()).save(any());
    }

    @Test
    void createRegistrationRequest_shouldRejectUnknownDistrict() {
        when(shelterRepository.existsByEmailIgnoreCase(EMAIL)).thenReturn(false);
        when(registrationRequestRepository.existsByEmailIgnoreCaseAndStatus(
                EMAIL, RegistrationStatus.PENDING)).thenReturn(false);
        when(districtRepository.findByNameIgnoreCase("Центральный")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> authService.createRegistrationRequest(validRegistrationRequest()));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(registrationRequestRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void createRegistrationRequest_shouldRejectNameShorterThanMinimum() {
        RegisterShelterRequest request = new RegisterShelterRequest(
                " A ", "Центральный", "Главная улица, 10",
                "Иван Иванов", "+79998887766", EMAIL, PASSWORD);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> authService.createRegistrationRequest(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(shelterRepository, registrationRequestRepository);
    }

    @Test
    void createRegistrationRequest_shouldRejectAddressLongerThanMaximum() {
        RegisterShelterRequest request = new RegisterShelterRequest(
                "Приют Лапа", "Центральный", "А".repeat(257),
                "Иван Иванов", "+79998887766", EMAIL, PASSWORD);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> authService.createRegistrationRequest(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(shelterRepository, registrationRequestRepository);
    }
}
