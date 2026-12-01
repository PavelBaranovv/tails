package ru.spbpu.tails.common.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.spbpu.tails.common.entity.AnimalPhoto;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AnimalPhotoRepository extends JpaRepository<AnimalPhoto, Long> {

    Optional<AnimalPhoto> findByAnimalIdAndMainTrue(Long animalId);

    List<AnimalPhoto> findByAnimalIdInAndMainTrue(Collection<Long> animalIds);

    List<AnimalPhoto> findByAnimalIdOrderBySortOrderAscIdAsc(Long animalId);
}
