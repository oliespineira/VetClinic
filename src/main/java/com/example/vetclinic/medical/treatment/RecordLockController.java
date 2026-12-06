package com.example.vetclinic.medical.treatment;

import com.example.vetclinic.medical.treatment.dto.RecordLockResponse;
import com.example.vetclinic.security.EmployeeUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The edit lock on an animal's medical file. The changes themselves (visits,
 * treatments, surgeries) take the lock automatically; these endpoints let a client
 * ask for it up front, see who has it, and give it back.
 */
@RestController
@RequestMapping("/api/animals/{animalId}/record-lock")
public class RecordLockController {

    private final RecordLockService recordLockService;

    public RecordLockController(RecordLockService recordLockService) {
        this.recordLockService = recordLockService;
    }

    /** 200 with the lock, or 204 when nobody is editing the file. */
    @GetMapping
    public ResponseEntity<RecordLockResponse> get(@PathVariable String animalId) {
        return recordLockService.activeLock(animalId)
                .map(lock -> ResponseEntity.ok(RecordLockResponse.from(lock)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    /** Start editing: 200 with the lock, or 409 if someone else holds it. */
    @PostMapping
    public RecordLockResponse lock(@AuthenticationPrincipal EmployeeUserDetails me, @PathVariable String animalId) {
        return RecordLockResponse.from(recordLockService.startEditing(me.getEmployeeId(), animalId));
    }

    /** Finish editing. The clinic manager can also free a lock someone else left behind. */
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@AuthenticationPrincipal EmployeeUserDetails me, @PathVariable String animalId) {
        recordLockService.release(me.getEmployeeId(), animalId);
    }
}
