package com.example.vetclinic.clientsandpatients;

import com.example.vetclinic.common.exception.BusinessRuleException;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.LocalDate;
import java.util.Set;

/** Livestock. Identified by an ear tag; may have a withdrawal period after medication. */
@Entity
@DiscriminatorValue("FARM")
public class FarmAnimal extends Animal {

    private static final Set<Species> LIVESTOCK =
            Set.of(Species.CATTLE, Species.SHEEP, Species.PIG, Species.HORSE);

    @Enumerated(EnumType.STRING)
    private Species livestockType;

    private String earTagNumber;

    /** Last day of the current withdrawal period, or null if there is none. */
    private LocalDate withdrawalEndDate;

    protected FarmAnimal() {
    }

    public FarmAnimal(String id, String name, Client owner, LocalDate dateOfBirth,
                      Species livestockType, String earTagNumber) {
        super(id, name, owner, dateOfBirth);
        if (livestockType == null) {
            throw new BusinessRuleException("A farm animal needs a livestock type: cattle, sheep, pig or horse");
        }
        if (!LIVESTOCK.contains(livestockType)) {
            throw new BusinessRuleException("Not a farm species: " + livestockType);
        }
        if (earTagNumber == null || earTagNumber.isBlank()) {
            throw new BusinessRuleException("A farm animal needs an ear tag number");
        }
        this.livestockType = livestockType;
        this.earTagNumber = earTagNumber;
    }

    @Override
    public Species getSpecies() {
        return livestockType;
    }

    public void applyWithdrawalPeriod(LocalDate treatedOn, int days) {
        if (treatedOn == null || days < 0) {
            throw new BusinessRuleException("Invalid withdrawal period");
        }
        LocalDate end = treatedOn.plusDays(days);
        if (withdrawalEndDate == null || end.isAfter(withdrawalEndDate)) {
            withdrawalEndDate = end;
        }
    }

    public boolean isSafeToSell(LocalDate date) {
        return withdrawalEndDate == null || date.isAfter(withdrawalEndDate);
    }

    public Species getLivestockType() { return livestockType; }
    public String getEarTagNumber() { return earTagNumber; }
    public LocalDate getWithdrawalEndDate() { return withdrawalEndDate; }
}