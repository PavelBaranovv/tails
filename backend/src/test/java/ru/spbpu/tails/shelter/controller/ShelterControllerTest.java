package ru.spbpu.tails.shelter.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.Principal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.spbpu.tails.auth.JwtAuthenticationFilter;
import ru.spbpu.tails.auth.SecurityConfig;
import ru.spbpu.tails.common.entity.AnimalStatus;
import ru.spbpu.tails.common.entity.ApplicationStatus;
import ru.spbpu.tails.common.entity.Gender;
import ru.spbpu.tails.common.entity.Species;
import ru.spbpu.tails.shelter.dto.request.UpdateShelterProfileRequest;
import ru.spbpu.tails.shelter.dto.response.ShelterApplicationResponse;
import ru.spbpu.tails.shelter.dto.response.ShelterPetResponse;
import ru.spbpu.tails.shelter.dto.response.ShelterProfileResponse;
import ru.spbpu.tails.shelter.service.ShelterService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ShelterController.class, excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE,
        classes = {SecurityConfig.class, JwtAuthenticationFilter.class}))
@AutoConfigureMockMvc(addFilters = false)
class ShelterControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private ShelterService shelterService;

    @Test
    void getProfileReturnsShelterProfile() throws Exception {
        Principal principal = () -> "shelter@example.com";
        ShelterProfileResponse response = new ShelterProfileResponse(
                "Happy Tails", "Central", "10 Main Street", "+79991234567");

        when(shelterService.getProfile(principal)).thenReturn(response);

        mockMvc.perform(get("/api/v1/shelter/profile").principal(principal))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(response)));
    }

    @Test
    void updateProfileReturnsUpdatedShelterProfile() throws Exception {
        Principal principal = () -> "shelter@example.com";
        ShelterProfileResponse response = new ShelterProfileResponse(
                "Happy Tails", "Central", "10 Main Street", "+79991234567");

        when(shelterService.updateProfile(any(Principal.class), any(UpdateShelterProfileRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/v1/shelter/profile")
                        .principal(principal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Happy Tails",
                                    "district": "Central",
                                    "address": "10 Main Street",
                                    "phone": "+79991234567"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(response)));

        verify(shelterService).updateProfile(any(Principal.class), any(UpdateShelterProfileRequest.class));
    }

    @Test
    void getPetsReturnsPetsWithFilters() throws Exception {
        Principal principal = () -> "shelter@example.com";
        List<ShelterPetResponse> response = List.of(
                new ShelterPetResponse(
                        7L,
                        "http://localhost:9000/photo.jpg",
                        Species.DOG,
                        null,
                        "Rex",
                        "2 года",
                        (short) 12,
                        (short) 2024,
                        Gender.MALE,
                        "Mixed",
                        AnimalStatus.AVAILABLE
                )
        );

        when(shelterService.getPets(any(Principal.class), eq(AnimalStatus.AVAILABLE), eq(Species.DOG)))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/shelter/pets")
                        .principal(principal)
                        .param("status", "AVAILABLE")
                        .param("species", "DOG"))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(response)));

        verify(shelterService).getPets(any(Principal.class), eq(AnimalStatus.AVAILABLE), eq(Species.DOG));
    }

    @Test
    void getApplicationsReturnsShelterApplicationsWithStatusFilter() throws Exception {
        Principal principal = () -> "shelter@example.com";
        List<ShelterApplicationResponse> response = List.of(
                new ShelterApplicationResponse(
                        19L,
                        ApplicationStatus.NEW,
                        "Alex Smith",
                        "+79998887766",
                        7L,
                        "Rex"
                )
        );

        when(shelterService.getApplications(any(Principal.class), eq(ApplicationStatus.NEW))).thenReturn(response);

        mockMvc.perform(get("/api/v1/shelter/applications")
                        .principal(principal)
                        .param("status", "NEW"))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(response)));

        verify(shelterService).getApplications(any(Principal.class), eq(ApplicationStatus.NEW));
    }
}
