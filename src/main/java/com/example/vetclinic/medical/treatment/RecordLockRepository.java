package com.example.vetclinic.medical.treatment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RecordLockRepository extends JpaRepository<RecordLock, Long> {

    Optional<RecordLock> findByAnimalId(String animalId);
}
