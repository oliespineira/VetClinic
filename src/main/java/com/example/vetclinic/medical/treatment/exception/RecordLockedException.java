package com.example.vetclinic.medical.treatment.exception;

import com.example.vetclinic.common.exception.ConflictException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Another employee holds the edit lock on this animal's medical file (409 Conflict). */
public class RecordLockedException extends ConflictException {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    public RecordLockedException(String animalName, String holderName, LocalDateTime expiresAt) {
        super(animalName + "'s record is currently being edited by " + holderName
                + " (until " + expiresAt.format(TIME) + "). Please wait until the record becomes available.");
    }

    /** Used when two people grab the lock at the same moment and we only know we lost. */
    public RecordLockedException(String animalName) {
        super(animalName + "'s record is currently being edited by another specialist."
                + " Please wait until the record becomes available.");
    }
}
