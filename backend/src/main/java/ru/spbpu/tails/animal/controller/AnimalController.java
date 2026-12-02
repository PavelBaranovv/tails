package ru.spbpu.tails.animal.controller;

import jakarta.validation.Valid;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import ru.spbpu.tails.animal.dto.request.AnimalRequest;
import ru.spbpu.tails.animal.dto.request.AnimalStatusRequest;
import ru.spbpu.tails.animal.dto.response.AnimalPhotoResponse;
import ru.spbpu.tails.animal.dto.response.AnimalSummaryResponse;
import ru.spbpu.tails.animal.dto.response.AnimalResponse;
import ru.spbpu.tails.animal.service.AnimalService;
import ru.spbpu.tails.common.entity.AnimalStatus;
import ru.spbpu.tails.common.entity.Species;

@RestController
@RequestMapping("/api/v1/animals")
@RequiredArgsConstructor
public class AnimalController {

    private final AnimalService animalService;

    @GetMapping
    public Page<AnimalSummaryResponse> getAnimals(
            @RequestParam(required = false) String district,
            @RequestParam(required = false) Species species,
            @RequestParam(required = false) Integer minAge,
            @RequestParam(required = false) Integer maxAge,
            @RequestParam(required = false) AnimalStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return animalService.getAnimals(district, species, minAge, maxAge, status, page, size);
    }

    @GetMapping("/{animalId}")
    public AnimalResponse getAnimalById(@PathVariable Long animalId) {
        return animalService.getAnimalById(animalId);
    }

    @PostMapping
    public ResponseEntity<AnimalResponse> createAnimal(
            @Valid @RequestBody AnimalRequest request,
            Principal principal
    ) {
        AnimalResponse response = animalService.createAnimal(request, principal);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping(value = "/{animalId}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AnimalPhotoResponse> uploadPhoto(
            @PathVariable Long animalId,
            @RequestParam("file") MultipartFile file
    ) {
        AnimalPhotoResponse response = animalService.uploadPhoto(animalId, file);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{animalId}")
    public AnimalResponse updateAnimal(
            @PathVariable Long animalId,
            @Valid @RequestBody AnimalRequest request,
            Principal principal
    ) {
        return animalService.updateAnimal(animalId, request, principal);
    }

    @DeleteMapping("/{animalId}")
    public ResponseEntity<Void> deleteAnimal(
            @PathVariable Long animalId,
            Principal principal
    ) {
        animalService.deleteAnimal(animalId, principal);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{animalId}/status")
    public AnimalResponse updateAnimalStatus(
            @PathVariable Long animalId,
            @Valid @RequestBody AnimalStatusRequest request,
            Principal principal
    ) {
        return animalService.updateAnimalStatus(animalId, request, principal);
    }
}
