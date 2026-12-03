package com.example.vetclinic.clientsandpatients;

import java.util.Optional;

/**
 * Builds readable IDs such as OWN-0001 and PET-0001 from the highest existing one.
 * Using the highest ID (not count() + 1) means an ID is never reused,
 * even if a record is deleted.
 */
final class IdGenerator {

    private IdGenerator() {
    }

    static String next(String prefix, Optional<String> highestId) {
        int last = highestId
                .map(id -> Integer.parseInt(id.substring(prefix.length() + 1)))
                .orElse(0);
        return String.format("%s-%04d", prefix, last + 1);
    }
}