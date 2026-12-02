package ru.spbpu.tails.common.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.spbpu.tails.common.entity.Admin;

import java.util.Optional;

public interface AdminRepository extends JpaRepository<Admin, Long> {
    Optional<Admin> findByEmail(String email);
}