package ru.spbpu.tails.animal.service;

import jakarta.persistence.EntityNotFoundException;
import java.security.Principal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;
import ru.spbpu.tails.animal.dto.request.AnimalRequest;
import ru.spbpu.tails.animal.dto.request.AnimalStatusRequest;
import ru.spbpu.tails.animal.dto.response.AnimalPhotoResponse;
import ru.spbpu.tails.animal.dto.response.AnimalResponse;
import ru.spbpu.tails.animal.dto.response.AnimalSummaryResponse;
import ru.spbpu.tails.common.entity.Animal;
import ru.spbpu.tails.common.entity.AnimalPhoto;
import ru.spbpu.tails.common.entity.AnimalStatus;
import ru.spbpu.tails.common.entity.Gender;
import ru.spbpu.tails.common.entity.Shelter;
import ru.spbpu.tails.common.entity.Species;
import ru.spbpu.tails.common.repository.AnimalPhotoRepository;
import ru.spbpu.tails.common.repository.AnimalRepository;
import ru.spbpu.tails.common.repository.ShelterRepository;
import ru.spbpu.tails.common.storage.PhotoStorage;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnimalServiceTest {

    @Mock
    private AnimalRepository animalRepository;

    @Mock
    private ShelterRepository shelterRepository;

    @Mock
    private AnimalPhotoRepository animalPhotoRepository;

    @Mock
    private PhotoStorage photoStorage;

    @InjectMocks
    private AnimalService animalService;

    private Animal animal;
    private Shelter shelter;

    @BeforeEach
    void setUp() {
        shelter = new Shelter();
        shelter.setId(1L);
        shelter.setName("Приют Добрые лапы");
        shelter.setEmail("shelter@example.com");

        lenient().when(shelterRepository.findByEmailIgnoreCase("shelter@example.com")).thenReturn(Optional.of(shelter));

        animal = new Animal();
        animal.setId(1L);
        animal.setShelter(shelter);
        animal.setName("Барсик");
        animal.setSpecies(Species.CAT);
        animal.setBreed("Британская");
        animal.setGender(Gender.MALE);
        animal.setBirthMonth((short) 5);
        animal.setBirthYear((short) 2024);
        animal.setDescription("Спокойный и дружелюбный кот.");
        animal.setStatus(AnimalStatus.AVAILABLE);
    }

    private Principal shelterPrincipal() {
        return () -> "shelter@example.com";
    }

    private AnimalRequest createAnimalRequest() {
        AnimalRequest request = new AnimalRequest();
        request.setName("Барсик");
        request.setSpecies(Species.CAT);
        request.setBreed("Британская");
        request.setGender(Gender.MALE);
        request.setBirthMonth((short) 5);
        request.setBirthYear((short) 2024);
        request.setDescription("Спокойный и дружелюбный кот.");
        return request;
    }

    @Test
    void getAnimals_shouldReturnAnimals() {
        Page<Animal> animalPage = new PageImpl<>(List.of(animal));

        when(animalRepository.findAllWithFilters(isNull(), isNull(), isNull(), isNull(), isNull(), any(PageRequest.class)))
                .thenReturn(animalPage);

        Page<AnimalSummaryResponse> result = animalService.getAnimals(null, null, null, null, null, 1, 10);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals("Барсик", result.getContent().getFirst().getName());

        verify(animalRepository).findAllWithFilters(isNull(), isNull(), isNull(), isNull(), isNull(), any(PageRequest.class));
    }

    @Test
    void getAnimals_shouldReturnAnimalsWithMainPhoto() {
        Page<Animal> animalPage = new PageImpl<>(List.of(animal));

        AnimalPhoto photo = new AnimalPhoto();
        photo.setAnimal(animal);
        photo.setObjectKey("animals/1/cat.jpg");
        photo.setMain(true);

        when(animalRepository.findAllWithFilters(isNull(), isNull(), isNull(), isNull(), isNull(), any(PageRequest.class)))
                .thenReturn(animalPage);
        when(animalPhotoRepository.findByAnimalIdInAndMainTrue(List.of(1L))).thenReturn(List.of(photo));
        when(photoStorage.getUrl("animals/1/cat.jpg")).thenReturn("http://localhost:9000/animal-photos/animals/1/cat.jpg");

        Page<AnimalSummaryResponse> result = animalService.getAnimals(null, null, null, null, null, 1, 10);

        assertEquals("http://localhost:9000/animal-photos/animals/1/cat.jpg", result.getContent().getFirst().getPhotoUrl());

        verify(animalPhotoRepository).findByAnimalIdInAndMainTrue(List.of(1L));
        verify(photoStorage).getUrl("animals/1/cat.jpg");
    }

    @Test
    void getAnimals_shouldReturnAnimalsWithoutMainPhoto() {
        Page<Animal> animalPage = new PageImpl<>(List.of(animal));

        when(animalRepository.findAllWithFilters(isNull(), isNull(), isNull(), isNull(), isNull(), any(PageRequest.class)))
                .thenReturn(animalPage);
        when(animalPhotoRepository.findByAnimalIdInAndMainTrue(List.of(1L))).thenReturn(List.of());

        Page<AnimalSummaryResponse> result = animalService.getAnimals(null, null, null, null, null, 1, 10);

        assertNotNull(result);
        assertNull(result.getContent().getFirst().getPhotoUrl());

        verify(photoStorage, never()).getUrl(anyString());
    }

    @Test
    void getAnimals_shouldReturnEmptyPage() {
        Page<Animal> animalPage = new PageImpl<>(List.of());

        when(animalRepository.findAllWithFilters(isNull(), isNull(), isNull(), isNull(), isNull(), any(PageRequest.class)))
                .thenReturn(animalPage);

        Page<AnimalSummaryResponse> result = animalService.getAnimals(null, null, null, null, null, 1, 10);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(animalPhotoRepository, never()).findByAnimalIdInAndMainTrue(anyList());
    }

    @Test
    void getAnimals_shouldTrimDistrict() {
        Page<Animal> animalPage = new PageImpl<>(List.of(animal));

        when(animalRepository.findAllWithFilters(eq("Центральный"), isNull(), isNull(), isNull(), isNull(), any(PageRequest.class)))
                .thenReturn(animalPage);

        animalService.getAnimals(" Центральный ", null, null, null, null, 1, 10);

        verify(animalRepository).findAllWithFilters(eq("Центральный"), isNull(), isNull(), isNull(), isNull(), any(PageRequest.class));
    }

    @Test
    void getAnimals_shouldTreatBlankDistrictAsNull() {
        Page<Animal> animalPage = new PageImpl<>(List.of(animal));

        when(animalRepository.findAllWithFilters(isNull(), isNull(), isNull(), isNull(), isNull(), any(PageRequest.class)))
                .thenReturn(animalPage);

        animalService.getAnimals("   ", null, null, null, null, 1, 10);

        verify(animalRepository).findAllWithFilters(isNull(), isNull(), isNull(), isNull(), isNull(), any(PageRequest.class));
    }

    @Test
    void getAnimals_shouldThrowExceptionWhenPageIsInvalid() {
        assertThrows(IllegalArgumentException.class, () -> animalService.getAnimals(null, null, null, null, null, 0, 10));

        verifyNoInteractions(animalRepository, animalPhotoRepository, photoStorage);
    }

    @Test
    void getAnimals_shouldThrowExceptionWhenSizeIsInvalid() {
        assertThrows(IllegalArgumentException.class, () -> animalService.getAnimals(null, null, null, null, null, 1, 0));

        verifyNoInteractions(animalRepository, animalPhotoRepository, photoStorage);
    }

    @Test
    void getAnimalById_shouldReturnAnimal() {
        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));
        when(animalPhotoRepository.findByAnimalIdOrderBySortOrderAscIdAsc(1L)).thenReturn(List.of());

        AnimalResponse result = animalService.getAnimalById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Барсик", result.getName());
        assertEquals(Species.CAT, result.getSpecies());
        assertEquals(AnimalStatus.AVAILABLE, result.getStatus());

        verify(animalRepository).findById(1L);
    }

    @Test
    void getAnimalById_shouldReturnPhotos() {
        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));

        AnimalPhoto photo = new AnimalPhoto();
        photo.setAnimal(animal);
        photo.setObjectKey("animals/1/cat.jpg");

        when(animalPhotoRepository.findByAnimalIdOrderBySortOrderAscIdAsc(1L)).thenReturn(List.of(photo));
        when(photoStorage.getUrl("animals/1/cat.jpg")).thenReturn("http://localhost:9000/animal-photos/animals/1/cat.jpg");

        AnimalResponse result = animalService.getAnimalById(1L);

        assertNotNull(result.getPhotos());
        assertEquals(1, result.getPhotos().size());
        assertEquals("http://localhost:9000/animal-photos/animals/1/cat.jpg", result.getPhotos().getFirst().getUrl());

        verify(photoStorage).getUrl("animals/1/cat.jpg");
    }

    @Test
    void getAnimalById_shouldThrowExceptionWhenAnimalNotFound() {
        when(animalRepository.findById(100L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> animalService.getAnimalById(100L));

        verify(animalRepository).findById(100L);
        verifyNoInteractions(animalPhotoRepository, photoStorage);
    }

    @Test
    void createAnimal_shouldSaveAndReturnAnimal() {
        AnimalRequest request = createAnimalRequest();

        when(animalRepository.save(any(Animal.class))).thenAnswer(invocation -> {
            Animal saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        AnimalResponse result = animalService.createAnimal(request, shelterPrincipal());

        assertNotNull(result);
        assertEquals("Барсик", result.getName());
        assertEquals(Species.CAT, result.getSpecies());
        assertEquals(AnimalStatus.AVAILABLE, result.getStatus());

        verify(shelterRepository).findByEmailIgnoreCase("shelter@example.com");
        verify(animalRepository).save(any(Animal.class));
    }

    @Test
    void createAnimal_shouldThrowExceptionWhenShelterNotFound() {
        AnimalRequest request = createAnimalRequest();

        when(shelterRepository.findByEmailIgnoreCase("shelter@example.com")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> animalService.createAnimal(request, shelterPrincipal()));

        assertEquals(403, exception.getStatusCode().value());
        verify(animalRepository, never()).save(any(Animal.class));
    }

    @Test
    void createAnimal_shouldThrowExceptionWhenPrincipalIsNull() {
        assertThrows(ResponseStatusException.class,
                () -> animalService.createAnimal(createAnimalRequest(), null));

        verifyNoInteractions(shelterRepository, animalRepository);
    }

    @Test
    void createAnimal_shouldThrowExceptionWhenPrincipalNameIsBlank() {
        Principal principal = () -> "   ";

        assertThrows(ResponseStatusException.class,
                () -> animalService.createAnimal(createAnimalRequest(), principal));

        verifyNoInteractions(shelterRepository, animalRepository);
    }

    @Test
    void updateAnimal_shouldUpdateAndReturnAnimal() {
        AnimalRequest request = createAnimalRequest();
        request.setName("Мурзик");
        request.setBreed("Дворовый");
        request.setBirthMonth((short) 3);
        request.setBirthYear((short) 2023);
        request.setDescription("Активный и добрый кот.");

        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));
        when(animalRepository.save(any(Animal.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(animalPhotoRepository.findByAnimalIdOrderBySortOrderAscIdAsc(1L)).thenReturn(List.of());

        AnimalResponse result = animalService.updateAnimal(1L, request, shelterPrincipal());

        assertNotNull(result);
        assertEquals("Мурзик", result.getName());
        assertEquals("Дворовый", result.getBreed());
        assertEquals((short) 2023, result.getBirthYear());

        verify(animalRepository).save(animal);
    }

    @Test
    void updateAnimal_shouldThrowExceptionWhenAnimalNotFound() {
        when(animalRepository.findById(100L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> animalService.updateAnimal(100L, createAnimalRequest(), shelterPrincipal()));

        verify(animalRepository, never()).save(any(Animal.class));
    }

    @Test
    void updateAnimal_shouldRejectAnimalBelongingToAnotherShelter() {
        Shelter anotherShelter = new Shelter();
        anotherShelter.setId(2L);
        animal.setShelter(anotherShelter);

        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> animalService.updateAnimal(1L, createAnimalRequest(), shelterPrincipal()));

        assertEquals(403, exception.getStatusCode().value());
        verify(animalRepository, never()).save(any(Animal.class));
    }

    @Test
    void deleteAnimal_shouldDeleteAnimal() {
        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));

        animalService.deleteAnimal(1L, shelterPrincipal());

        verify(animalRepository).findById(1L);
        verify(animalRepository).delete(animal);
    }

    @Test
    void deleteAnimal_shouldThrowExceptionWhenAnimalNotFound() {
        when(animalRepository.findById(100L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> animalService.deleteAnimal(100L, shelterPrincipal()));

        verify(animalRepository, never()).delete(any(Animal.class));
    }

    @Test
    void deleteAnimal_shouldRejectAnimalBelongingToAnotherShelter() {
        Shelter anotherShelter = new Shelter();
        anotherShelter.setId(2L);
        animal.setShelter(anotherShelter);

        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));

        assertThrows(ResponseStatusException.class, () -> animalService.deleteAnimal(1L, shelterPrincipal()));

        verify(animalRepository, never()).delete(any(Animal.class));
    }

    @Test
    void updateAnimalStatus_shouldChangeStatus() {
        AnimalStatusRequest request = new AnimalStatusRequest();
        request.setStatus(AnimalStatus.ADOPTED);

        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));
        when(animalRepository.save(any(Animal.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(animalPhotoRepository.findByAnimalIdOrderBySortOrderAscIdAsc(1L)).thenReturn(List.of());

        AnimalResponse result = animalService.updateAnimalStatus(1L, request, shelterPrincipal());

        assertNotNull(result);
        assertEquals(AnimalStatus.ADOPTED, result.getStatus());
        assertEquals("Барсик", result.getName());
        assertEquals(Species.CAT, result.getSpecies());

        verify(animalRepository).save(animal);
    }

    @Test
    void updateAnimalStatus_shouldThrowExceptionWhenAnimalNotFound() {
        AnimalStatusRequest request = new AnimalStatusRequest();
        request.setStatus(AnimalStatus.ADOPTED);

        when(animalRepository.findById(100L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> animalService.updateAnimalStatus(100L, request, shelterPrincipal()));

        verify(animalRepository, never()).save(any(Animal.class));
    }

    @Test
    void updateAnimalStatus_shouldRejectAnimalBelongingToAnotherShelter() {
        Shelter anotherShelter = new Shelter();
        anotherShelter.setId(2L);
        animal.setShelter(anotherShelter);

        AnimalStatusRequest request = new AnimalStatusRequest();
        request.setStatus(AnimalStatus.ADOPTED);

        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));

        assertThrows(ResponseStatusException.class,
                () -> animalService.updateAnimalStatus(1L, request, shelterPrincipal()));

        verify(animalRepository, never()).save(any(Animal.class));
    }

    @Test
    void uploadPhoto_shouldUploadFirstPhotoAsMain() {
        MockMultipartFile file = new MockMultipartFile("file", "cat.jpg", "image/jpeg", new byte[]{1, 2, 3});

        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));
        when(animalPhotoRepository.findByAnimalIdOrderBySortOrderAscIdAsc(1L)).thenReturn(List.of());
        when(animalPhotoRepository.save(any(AnimalPhoto.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(photoStorage.getUrl(anyString())).thenReturn("photo-url");

        AnimalPhotoResponse result = animalService.uploadPhoto(1L, file);

        assertNotNull(result);
        assertEquals("photo-url", result.getUrl());

        ArgumentCaptor<AnimalPhoto> photoCaptor = ArgumentCaptor.forClass(AnimalPhoto.class);
        verify(animalPhotoRepository).save(photoCaptor.capture());

        AnimalPhoto savedPhoto = photoCaptor.getValue();

        assertEquals(animal, savedPhoto.getAnimal());
        assertTrue(savedPhoto.isMain());
        assertEquals(0, savedPhoto.getSortOrder());
        assertEquals("image/jpeg", savedPhoto.getContentType());
        assertEquals(3, savedPhoto.getSizeBytes());
        assertTrue(savedPhoto.getObjectKey().startsWith("animals/1/"));
        assertTrue(savedPhoto.getObjectKey().endsWith(".jpg"));

        verify(photoStorage).upload(eq(savedPhoto.getObjectKey()), any(), eq(3L), eq("image/jpeg"));
    }

    @Test
    void uploadPhoto_shouldUploadNextPhotoAsNotMain() {
        MockMultipartFile file = new MockMultipartFile("file", "cat.png", "image/png", new byte[]{1, 2, 3});

        AnimalPhoto existingPhoto = new AnimalPhoto();
        existingPhoto.setAnimal(animal);
        existingPhoto.setMain(true);
        existingPhoto.setSortOrder((short) 0);

        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));
        when(animalPhotoRepository.findByAnimalIdOrderBySortOrderAscIdAsc(1L)).thenReturn(List.of(existingPhoto));
        when(animalPhotoRepository.save(any(AnimalPhoto.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(photoStorage.getUrl(anyString())).thenReturn("photo-url");

        animalService.uploadPhoto(1L, file);

        ArgumentCaptor<AnimalPhoto> photoCaptor = ArgumentCaptor.forClass(AnimalPhoto.class);
        verify(animalPhotoRepository).save(photoCaptor.capture());

        AnimalPhoto savedPhoto = photoCaptor.getValue();

        assertFalse(savedPhoto.isMain());
        assertEquals(1, savedPhoto.getSortOrder());
        assertEquals("image/png", savedPhoto.getContentType());
        assertTrue(savedPhoto.getObjectKey().endsWith(".png"));
    }

    @Test
    void uploadPhoto_shouldThrowExceptionWhenAnimalNotFound() {
        MockMultipartFile file = new MockMultipartFile("file", "cat.jpg", "image/jpeg", new byte[]{1, 2, 3});

        when(animalRepository.findById(100L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> animalService.uploadPhoto(100L, file));

        verifyNoInteractions(animalPhotoRepository, photoStorage);
    }

    @Test
    void uploadPhoto_shouldThrowExceptionWhenFileIsEmpty() {
        MockMultipartFile file = new MockMultipartFile("file", "empty.jpg", "image/jpeg", new byte[0]);

        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));

        assertThrows(IllegalArgumentException.class, () -> animalService.uploadPhoto(1L, file));

        verifyNoInteractions(photoStorage);
        verify(animalPhotoRepository, never()).save(any(AnimalPhoto.class));
    }

    @Test
    void uploadPhoto_shouldThrowExceptionWhenFileIsTooLarge() {
        MockMultipartFile file = new MockMultipartFile("file", "large.jpg", "image/jpeg", new byte[5 * 1024 * 1024 + 1]);

        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));

        assertThrows(IllegalArgumentException.class, () -> animalService.uploadPhoto(1L, file));

        verifyNoInteractions(photoStorage);
        verify(animalPhotoRepository, never()).save(any(AnimalPhoto.class));
    }

    @Test
    void uploadPhoto_shouldThrowExceptionWhenContentTypeIsUnsupported() {
        MockMultipartFile file = new MockMultipartFile("file", "document.txt", "text/plain", new byte[]{1, 2, 3});

        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));

        assertThrows(IllegalArgumentException.class, () -> animalService.uploadPhoto(1L, file));

        verifyNoInteractions(photoStorage);
        verify(animalPhotoRepository, never()).save(any(AnimalPhoto.class));
    }

    @Test
    void uploadPhoto_shouldDeleteUploadedObjectWhenMetadataSaveFails() {
        MockMultipartFile file = new MockMultipartFile("file", "cat.jpg", "image/jpeg", new byte[]{1, 2, 3});

        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));
        when(animalPhotoRepository.findByAnimalIdOrderBySortOrderAscIdAsc(1L)).thenReturn(List.of());
        when(animalPhotoRepository.save(any(AnimalPhoto.class))).thenThrow(new IllegalStateException("Database error"));

        assertThrows(IllegalStateException.class, () -> animalService.uploadPhoto(1L, file));

        ArgumentCaptor<String> objectKeyCaptor = ArgumentCaptor.forClass(String.class);
        verify(photoStorage).upload(objectKeyCaptor.capture(), any(), eq(3L), eq("image/jpeg"));
        verify(photoStorage).delete(objectKeyCaptor.getValue());
    }
}
