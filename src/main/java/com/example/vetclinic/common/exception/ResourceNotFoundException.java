package com.example.vetclinic.common.exception;

/**
 * Generic 404 for any entity looked up by ID, e.g. new ResourceNotFoundException("Animal", id).
 * Modules can use this directly or create a more specific subclass of NotFoundException.
 */
public class ResourceNotFoundException extends NotFoundException {

    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " not found: " + id);
    }
}
