package ru.spbpu.tails.animal.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.spbpu.tails.animal.dto.request.AnimalRequest;
import ru.spbpu.tails.animal.dto.request.AnimalStatusRequest;
import ru.spbpu.tails.animal.dto.response.AnimalPhotoResponse;
import ru.spbpu.tails.animal.dto.response.AnimalResponse;
import ru.spbpu.tails.animal.dto.response.AnimalSummaryResponse;
import ru.spbpu.tails.animal.service.AnimalService;
import ru.spbpu.tails.auth.JwtAuthenticationFilter;
import ru.spbpu.tails.auth.SecurityConfig;
import ru.spbpu.tails.common.entity.AnimalStatus;
import ru.spbpu.tails.common.entity.Gender;
import ru.spbpu.tails.common.entity.Species;

import java.security.Principal;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AnimalController.class, excludeFilters = {
        @org.springframework.context.annotation.ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {SecurityConfig.class, JwtAuthenticationFilter.class})
})
@AutoConfigureMockMvc(addFilters = false)
class AnimalControllerTest {

    private static final String SHELTER_EMAIL = "shelter@example.com";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AnimalService animalService;

    private AnimalResponse animalResponse;
    private AnimalSummaryResponse animalSummaryResponse;

    @BeforeEach
    void setUp() {
        animalResponse = new AnimalResponse();
        animalResponse.setId(1L);
        animalResponse.setName("Барсик");
        animalResponse.setSpecies(Species.CAT);
        animalResponse.setGender(Gender.MALE);
        animalResponse.setStatus(AnimalStatus.AVAILABLE);

        animalSummaryResponse = new AnimalSummaryResponse();
        animalSummaryResponse.setId(1L);
        animalSummaryResponse.setName("Барсик");
        animalSummaryResponse.setSpecies(Species.CAT);
        animalSummaryResponse.setGender(Gender.MALE);
        animalSummaryResponse.setStatus(AnimalStatus.AVAILABLE);
    }

    @Test
    void getAnimals_shouldReturnAnimals() throws Exception {
        Page<AnimalSummaryResponse> page = new PageImpl<>(List.of(animalSummaryResponse), PageRequest.of(0, 10), 1);
        when(animalService.getAnimals(null, null, null, null, null, 1, 10)).thenReturn(page);

        mockMvc.perform(get("/api/v1/animals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Барсик"))
                .andExpect(jsonPath("$.content[0].species").value("CAT"))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(animalService).getAnimals(null, null, null, null, null, 1, 10);
    }

    @Test
    void getAnimals_shouldPassFiltersAndPagination() throws Exception {
        Page<AnimalSummaryResponse> page = new PageImpl<>(List.of(animalSummaryResponse), PageRequest.of(1, 5), 1);
        when(animalService.getAnimals("Центральный", Species.CAT, 1, 5, AnimalStatus.AVAILABLE, 2, 5)).thenReturn(page);

        mockMvc.perform(get("/api/v1/animals")
                        .param("district", "Центральный")
                        .param("species", "CAT")
                        .param("minAge", "1")
                        .param("maxAge", "5")
                        .param("status", "AVAILABLE")
                        .param("page", "2")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Барсик"));

        verify(animalService).getAnimals("Центральный", Species.CAT, 1, 5, AnimalStatus.AVAILABLE, 2, 5);
    }

    @Test
    void getAnimalById_shouldReturnAnimal() throws Exception {
        when(animalService.getAnimalById(1L)).thenReturn(animalResponse);

        mockMvc.perform(get("/api/v1/animals/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Барсик"))
                .andExpect(jsonPath("$.species").value("CAT"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        verify(animalService).getAnimalById(1L);
    }

    @Test
    void createAnimal_shouldReturnCreated() throws Exception {
        when(animalService.createAnimal(any(AnimalRequest.class), any(Principal.class))).thenReturn(animalResponse);

        String body = """
                {
                    "name": "Барсик",
                    "species": "CAT",
                    "breed": "Британская",
                    "gender": "MALE",
                    "birthMonth": 5,
                    "birthYear": 2024,
                    "description": "Спокойный и дружелюбный кот."
                }
                """;

        mockMvc.perform(post("/api/v1/animals")
                        .principal(() -> SHELTER_EMAIL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Барсик"));

        verify(animalService).createAnimal(any(AnimalRequest.class), argThat(principal -> principal != null && SHELTER_EMAIL.equals(principal.getName())));
    }

    @Test
    void createAnimal_shouldReturnBadRequestWhenRequestIsInvalid() throws Exception {
        String body = """
                {
                    "name": "",
                    "species": null
                }
                """;

        mockMvc.perform(post("/api/v1/animals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(animalService);
    }

    @Test
    void uploadPhoto_shouldReturnCreated() throws Exception {
        AnimalPhotoResponse photoResponse = new AnimalPhotoResponse();
        photoResponse.setUrl("http://localhost:9000/animal-photos/animals/1/cat.jpg");

        MockMultipartFile file = new MockMultipartFile("file", "cat.jpg", "image/jpeg", new byte[]{1, 2, 3});
        when(animalService.uploadPhoto(1L, file)).thenReturn(photoResponse);

        mockMvc.perform(multipart("/api/v1/animals/1/photos").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url").value("http://localhost:9000/animal-photos/animals/1/cat.jpg"));

        verify(animalService).uploadPhoto(eq(1L), any());
    }

    @Test
    void updateAnimal_shouldReturnUpdatedAnimal() throws Exception {
        when(animalService.updateAnimal(eq(1L), any(AnimalRequest.class), any(Principal.class))).thenReturn(animalResponse);
        String body = """
                {
                    "name": "Барсик",
                    "species": "CAT",
                    "breed": "Британская",
                    "gender": "MALE",
                    "description": "Спокойный и дружелюбный кот."
                }
                """;

        mockMvc.perform(put("/api/v1/animals/1")
                        .principal(() -> SHELTER_EMAIL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Барсик"));

        verify(animalService).updateAnimal(eq(1L), any(AnimalRequest.class), argThat(principal -> principal != null && SHELTER_EMAIL.equals(principal.getName())));
    }

    @Test
    void deleteAnimal_shouldReturnNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/animals/1")
                        .principal(() -> SHELTER_EMAIL))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(animalService).deleteAnimal(eq(1L), argThat(principal -> principal != null && SHELTER_EMAIL.equals(principal.getName())));
    }

    @Test
    void updateAnimalStatus_shouldReturnUpdatedAnimal() throws Exception {
        when(animalService.updateAnimalStatus(eq(1L), any(AnimalStatusRequest.class), any(Principal.class))).thenReturn(animalResponse);

        String body = """
                {
                    "status": "AVAILABLE"
                }
                """;

        mockMvc.perform(patch("/api/v1/animals/1/status")
                        .principal(() -> SHELTER_EMAIL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        verify(animalService).updateAnimalStatus(eq(1L), any(AnimalStatusRequest.class), argThat(principal -> principal != null && SHELTER_EMAIL.equals(principal.getName())));
    }

    @Test
    void updateAnimalStatus_shouldReturnBadRequestWhenStatusIsMissing() throws Exception {
        String body = """
                {
                    "status": null
                }
                """;

        mockMvc.perform(patch("/api/v1/animals/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(animalService);
    }
}
