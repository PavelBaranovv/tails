package ru.spbpu.tails.application.controller;

import java.security.Principal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.spbpu.tails.application.dto.request.CreateApplicationRequest;
import ru.spbpu.tails.application.dto.request.UpdateApplicationStatusRequest;
import ru.spbpu.tails.application.dto.response.CreateApplicationResponse;
import ru.spbpu.tails.application.dto.response.UpdateApplicationStatusResponse;
import ru.spbpu.tails.application.service.ApplicationService;
import ru.spbpu.tails.auth.service.JwtService;
import ru.spbpu.tails.common.entity.ApplicationStatus;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = ApplicationController.class)
@Import(ApplicationController.class)
class ApplicationControllerTest {

    private static final Long APPLICATION_ID = 19L;
    private static final Long ANIMAL_ID = 7L;
    private static final String SHELTER_EMAIL = "shelter@example.com";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ApplicationService applicationService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void createApplication_shouldReturnCreated() throws Exception {
        when(applicationService.createApplication(any(CreateApplicationRequest.class)))
                .thenReturn(new CreateApplicationResponse(
                        APPLICATION_ID, ApplicationStatus.NEW));

        String body = """
                {
                    "animalId": 7,
                    "applicantName": "Alex Smith",
                    "applicantPhone": "+79998887766"
                }
                """;

        mockMvc.perform(post("/api/v1/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(APPLICATION_ID))
                .andExpect(jsonPath("$.status").value("NEW"));

        verify(applicationService).createApplication(any(CreateApplicationRequest.class));
    }

    @Test
    void changeStatus_shouldReturnUpdatedApplication() throws Exception {
        when(applicationService.changeStatus(
                any(Principal.class),
                eq(APPLICATION_ID),
                any(UpdateApplicationStatusRequest.class)))
                .thenReturn(new UpdateApplicationStatusResponse(
                        APPLICATION_ID,
                        ANIMAL_ID,
                        "Alex Smith",
                        "+79998887766",
                        ApplicationStatus.IN_PROGRESS));

        String body = """
                {
                    "status": "IN_PROGRESS"
                }
                """;

        mockMvc.perform(patch("/api/v1/applications/19/status")
                        .principal(() -> SHELTER_EMAIL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(APPLICATION_ID))
                .andExpect(jsonPath("$.animalId").value(ANIMAL_ID))
                .andExpect(jsonPath("$.applicantName").value("Alex Smith"))
                .andExpect(jsonPath("$.applicantPhone").value("+79998887766"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        verify(applicationService).changeStatus(
                any(Principal.class),
                eq(APPLICATION_ID),
                any(UpdateApplicationStatusRequest.class));
    }
}
