package com.example.vetclinic.medical.treatment.dto;

import com.example.vetclinic.medical.treatment.RecordLock;

import java.time.LocalDateTime;

/** Who is editing an animal's medical file, and until when. */
public record RecordLockResponse(
        String animalId,
        String animalName,
        Long lockedById,
        String lockedBy,
        LocalDateTime lockedAt,
        LocalDateTime expiresAt) {

    public static RecordLockResponse from(RecordLock lock) {
        return new RecordLockResponse(
                lock.getAnimal().getId(),
                lock.getAnimal().getName(),
                lock.getLockedBy().getId(),
                lock.getLockedBy().getName(),
                lock.getLockedAt(),
                lock.getExpiresAt());
    }
}
