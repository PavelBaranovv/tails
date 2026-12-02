package ru.spbpu.tails.auth.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import ru.spbpu.tails.auth.dto.request.LoginRequest;
import ru.spbpu.tails.auth.dto.request.RegisterShelterRequest;
import ru.spbpu.tails.auth.dto.response.LoginResponse;
import ru.spbpu.tails.auth.dto.response.RegisterShelterResponse;
import ru.spbpu.tails.auth.service.AuthService;
import ru.spbpu.tails.common.entity.RegistrationStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private static final String EMAIL = "shelter@tails.local";
    private static final String PASSWORD = "password123";

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    @Test
    void login_shouldReturnOkWithToken() {
        LoginRequest request = new LoginRequest(EMAIL, PASSWORD);
        LoginResponse response = new LoginResponse("jwt-token");

        when(authService.login(request)).thenReturn(response);

        ResponseEntity<LoginResponse> result = authController.login(request);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(response, result.getBody());
        verify(authService).login(request);
    }

    @Test
    void registerShelter_shouldReturnCreatedWithResponse() {
        RegisterShelterRequest request = new RegisterShelterRequest(
                "Приют Лапа",
                "Центральный",
                "Главная улица, 10",
                "Иван Иванов",
                "+79998887766",
                EMAIL,
                PASSWORD
        );

        RegisterShelterResponse response =
                new RegisterShelterResponse(42L, RegistrationStatus.PENDING);

        when(authService.createRegistrationRequest(request)).thenReturn(response);

        ResponseEntity<RegisterShelterResponse> result =
                authController.registerShelter(request);

        assertEquals(HttpStatus.CREATED, result.getStatusCode());
        assertEquals(response, result.getBody());
        verify(authService).createRegistrationRequest(request);
    }
}
