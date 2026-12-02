package ru.spbpu.tails.animal.service;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import ru.spbpu.tails.animal.dto.request.AnimalRequest;
import ru.spbpu.tails.animal.dto.request.AnimalStatusRequest;
import ru.spbpu.tails.animal.dto.response.AnimalPhotoResponse;
import ru.spbpu.tails.animal.dto.response.AnimalResponse;
import ru.spbpu.tails.animal.dto.response.AnimalSummaryResponse;
import ru.spbpu.tails.animal.dto.response.ShelterResponse;
import ru.spbpu.tails.common.entity.Animal;
import ru.spbpu.tails.common.entity.AnimalPhoto;
import ru.spbpu.tails.common.entity.AnimalStatus;
import ru.spbpu.tails.common.entity.Shelter;
import ru.spbpu.tails.common.entity.Species;
import ru.spbpu.tails.common.repository.AnimalPhotoRepository;
import ru.spbpu.tails.common.repository.AnimalRepository;
import ru.spbpu.tails.common.repository.ShelterRepository;
import ru.spbpu.tails.common.storage.PhotoStorage;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AnimalService {

    private static final long MAX_PHOTO_SIZE = 5 * 1024 * 1024;

    private final AnimalRepository animalRepository;
    private final ShelterRepository shelterRepository;
    private final AnimalPhotoRepository animalPhotoRepository;
    private final PhotoStorage photoStorage;

    public Page<AnimalSummaryResponse> getAnimals(
            @Nullable String district,
            @Nullable Species species,
            @Nullable Integer minAge,
            @Nullable Integer maxAge,
            @Nullable AnimalStatus status,
            int page,
            int size
    ) {
        if (page < 1 || size < 1) {
            throw new IllegalArgumentException("Page and size must be greater than 0");
        }

        if (district != null && district.isBlank()) {
            district = null;
        } else if (district != null) {
            district = district.trim();
        }

        Pageable pageable = PageRequest.of(page - 1, size);

        Page<Animal> animals = animalRepository.findAllWithFilters(district, species, status, minAge, maxAge, pageable);

        List<Long> animalIds = animals.getContent().stream()
                .map(Animal::getId)
                .toList();

        Map<Long, String> photoUrls = new HashMap<>();

        if (!animalIds.isEmpty()) {
            animalPhotoRepository.findByAnimalIdInAndMainTrue(animalIds)
                    .forEach(photo ->
                            photoUrls.put(photo.getAnimal().getId(), photoStorage.getUrl(photo.getObjectKey())));
        }

        return animals.map(animal -> toSummaryResponse(animal, photoUrls.get(animal.getId())));
    }

    public AnimalResponse getAnimalById(Long id) {
        Animal animal = animalRepository.findById(id).orElseThrow(() ->
                new EntityNotFoundException("Animal with id " + id + " not found"));
        return toResponse(animal);
    }

    private AnimalSummaryResponse toSummaryResponse(Animal animal, @Nullable String photoUrl) {
        AnimalSummaryResponse response = new AnimalSummaryResponse();

        response.setId(animal.getId());
        response.setName(animal.getName());
        response.setSpecies(animal.getSpecies());
        response.setOtherSpecies(animal.getSpeciesOther());
        response.setGender(animal.getGender());
        response.setBirthMonth(animal.getBirthMonth());
        response.setBirthYear(animal.getBirthYear());
        response.setStatus(animal.getStatus());
        response.setPhotoUrl(photoUrl);

        if (animal.getShelter() != null) {
            response.setShelterId(animal.getShelter().getId());
            response.setShelterName(animal.getShelter().getName());
            if (animal.getShelter().getDistrict() != null) {
                response.setDistrict(animal.getShelter().getDistrict().getName());
            }
        }

        return response;
    }

    private AnimalResponse toResponse(Animal animal) {
        AnimalResponse response = new AnimalResponse();

        response.setId(animal.getId());
        response.setName(animal.getName());
        response.setSpecies(animal.getSpecies());
        response.setOtherSpecies(animal.getSpeciesOther());
        response.setGender(animal.getGender());
        response.setBirthMonth(animal.getBirthMonth());
        response.setBirthYear(animal.getBirthYear());
        response.setBreed(animal.getBreed());
        response.setDescription(animal.getDescription());
        response.setStatus(animal.getStatus());

        if (animal.getShelter() != null) {
            ShelterResponse shelterResponse = new ShelterResponse();
            shelterResponse.setId(animal.getShelter().getId());
            shelterResponse.setName(animal.getShelter().getName());
            shelterResponse.setPhone(animal.getShelter().getPhone());
            shelterResponse.setAddress(animal.getShelter().getAddress());

            if (animal.getShelter().getDistrict() != null) {
                shelterResponse.setDistrict(animal.getShelter().getDistrict().getName());
            }

            response.setShelter(shelterResponse);
        }

        List<AnimalPhotoResponse> photos = animalPhotoRepository
                .findByAnimalIdOrderBySortOrderAscIdAsc(animal.getId())
                .stream()
                .map(photo -> {
                    AnimalPhotoResponse photoResponse = new AnimalPhotoResponse();
                    photoResponse.setUrl(photoStorage.getUrl(photo.getObjectKey()));
                    return photoResponse;
                })
                .toList();

        response.setPhotos(photos);

        return response;
    }

    @Transactional
    public AnimalPhotoResponse uploadPhoto(Long animalId, MultipartFile file) {
        Animal animal = animalRepository.findById(animalId).orElseThrow(() ->
                new EntityNotFoundException("Animal with id " + animalId + " not found"));

        if (file.isEmpty()) {
            throw new IllegalArgumentException("Photo file must not be empty");
        }

        if (file.getSize() > MAX_PHOTO_SIZE) {
            throw new IllegalArgumentException("Photo size must not exceed 5 MB");
        }

        String contentType = file.getContentType();

        String extension;
        if ("image/jpeg".equals(contentType)) {
            extension = "jpg";
        } else if ("image/png".equals(contentType)) {
            extension = "png";
        } else {
            throw new IllegalArgumentException("Only JPEG and PNG photos are allowed");
        }

        List<AnimalPhoto> existingPhotos = animalPhotoRepository
                .findByAnimalIdOrderBySortOrderAscIdAsc(animalId);

        if (existingPhotos.size() > Short.MAX_VALUE) {
            throw new IllegalStateException("Maximum number of photos has been reached");
        }

        boolean isMain = existingPhotos.isEmpty();
        short sortOrder = (short) existingPhotos.size();

        String objectKey = "animals/" + animalId + "/" + UUID.randomUUID() + "." + extension;

        try (InputStream inputStream = file.getInputStream()) {
            photoStorage.upload(objectKey, inputStream, file.getSize(), contentType);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read uploaded photo", e);
        }

        AnimalPhoto photo = new AnimalPhoto();
        photo.setAnimal(animal);
        photo.setObjectKey(objectKey);
        photo.setMain(isMain);
        photo.setSortOrder(sortOrder);
        photo.setContentType(contentType);
        photo.setSizeBytes((int) file.getSize());

        try {
            AnimalPhoto savedPhoto = animalPhotoRepository.save(photo);
            AnimalPhotoResponse response = new AnimalPhotoResponse();
            response.setUrl(photoStorage.getUrl(savedPhoto.getObjectKey()));
            return response;
        } catch (RuntimeException e) {
            try {
                photoStorage.delete(objectKey);
            } catch (RuntimeException cleanupException) {
                e.addSuppressed(cleanupException);
            }

            throw e;
        }
    }

    @Transactional
    public AnimalResponse createAnimal(AnimalRequest request, Principal principal) {
        Shelter shelter = getAuthenticatedShelter(principal);

        Animal animal = new Animal();

        animal.setShelter(shelter);
        animal.setName(request.getName());
        animal.setSpecies(request.getSpecies());
        animal.setSpeciesOther(request.getOtherSpecies());
        animal.setBreed(request.getBreed());
        animal.setGender(request.getGender());
        animal.setBirthMonth(request.getBirthMonth());
        animal.setBirthYear(request.getBirthYear());
        animal.setDescription(request.getDescription());
        animal.setStatus(AnimalStatus.AVAILABLE);

        Animal savedAnimal = animalRepository.save(animal);

        return toResponse(savedAnimal);
    }

    private Shelter getAuthenticatedShelter(Principal principal) {
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required");
        }

        return shelterRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Authenticated account is not a shelter"));
    }


    @Transactional
    public AnimalResponse updateAnimal(
            Long animalId,
            AnimalRequest request,
            Principal principal
    ) {

        Animal animal = animalRepository.findById(animalId)
                .orElseThrow(() -> new EntityNotFoundException("Animal with id " + animalId + " not found"));

        verifyAnimalOwnership(animal, principal);

        animal.setName(request.getName());
        animal.setSpecies(request.getSpecies());
        animal.setSpeciesOther(request.getOtherSpecies());
        animal.setBreed(request.getBreed());
        animal.setGender(request.getGender());
        animal.setBirthMonth(request.getBirthMonth());
        animal.setBirthYear(request.getBirthYear());
        animal.setDescription(request.getDescription());

        Animal updatedAnimal = animalRepository.save(animal);

        return toResponse(updatedAnimal);
    }

    @Transactional
    public void deleteAnimal(Long animalId, Principal principal) {

        Animal animal = animalRepository.findById(animalId)
                .orElseThrow(() -> new EntityNotFoundException("Animal with id " + animalId + " not found"));

        verifyAnimalOwnership(animal, principal);

        animalRepository.delete(animal);
    }

    @Transactional
    public AnimalResponse updateAnimalStatus(
            Long animalId,
            AnimalStatusRequest request,
            Principal principal
    ) {

        Animal animal = animalRepository.findById(animalId)
                .orElseThrow(() -> new EntityNotFoundException("Animal with id " + animalId + " not found"));

        verifyAnimalOwnership(animal, principal);

        animal.setStatus(request.getStatus());

        Animal updatedAnimal = animalRepository.save(animal);

        return toResponse(updatedAnimal);
    }

    private void verifyAnimalOwnership(Animal animal, Principal principal) {
        Shelter authenticatedShelter = getAuthenticatedShelter(principal);
        Shelter animalShelter = animal.getShelter();

        if (animalShelter == null
                || !Objects.equals(animalShelter.getId(), authenticatedShelter.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Animal does not belong to the authenticated shelter");
        }
    }
}
