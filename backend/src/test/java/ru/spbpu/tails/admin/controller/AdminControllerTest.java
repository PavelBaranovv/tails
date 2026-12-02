package ru.spbpu.tails.admin.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import ru.spbpu.tails.admin.dto.response.*;
import ru.spbpu.tails.admin.service.AdminService;
import ru.spbpu.tails.common.entity.RegistrationStatus;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock
    private AdminService adminService;

    @InjectMocks
    private AdminController adminController;

    @Test
    void getRegistrationRequests_shouldReturnRegistrationRequests() {
        RegistrationRequestResponse request = new RegistrationRequestResponse(
                1L,
                "Shelter",
                "Central",
                "Main street 1",
                "John Doe",
                "+123456789",
                "shelter@example.com"
        );

        RegistrationRequestListResponse expected = new RegistrationRequestListResponse(List.of(request));

        when(adminService.getRegistrationRequests()).thenReturn(expected);

        RegistrationRequestListResponse response = adminController.getRegistrationRequests();

        assertEquals(expected, response);
        verify(adminService).getRegistrationRequests();
    }

    @Test
    void getShelters_shouldReturnShelters() {
        ShelterResponse shelter = new ShelterResponse(
                1L,
                "Shelter",
                "+123456789",
                "shelter@example.com",
                "Central",
                "Main street 1",
                5L
        );

        ShelterListResponse expected = new ShelterListResponse(List.of(shelter));

        when(adminService.getShelters()).thenReturn(expected);

        ShelterListResponse response = adminController.getShelters();

        assertEquals(expected, response);
        verify(adminService).getShelters();
    }

    @Test
    void approveRegistration_shouldReturnApprovalResponse() {
        ApproveRegistrationResponse expected = new ApproveRegistrationResponse(1L, RegistrationStatus.APPROVED);

        when(adminService.approveRegistration(1L)).thenReturn(expected);

        ApproveRegistrationResponse response =
                adminController.approveRegistration(1L);

        assertEquals(expected, response);
        verify(adminService).approveRegistration(1L);
    }

    @Test
    void rejectRegistration_shouldReturnNoContent() {
        ResponseEntity<Void> response = adminController.rejectRegistration(1L);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        assertNull(response.getBody());
        verify(adminService).rejectRegistration(1L);
    }
}
