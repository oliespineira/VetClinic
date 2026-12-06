# VetClinic – UML class diagrams

These diagrams are drawn from the current code (package `com.example.vetclinic`). GitHub shows them as pictures. In IntelliJ, install the Mermaid plugin or paste a diagram into https://mermaid.live.

The model is split into five diagrams so each one stays readable:

1. [Franchise, staff, clients and animals](#1-franchise-staff-clients-and-animals)
2. [Medical: appointments, records, treatments, vaccinations, reminders](#2-medical)
3. [Stock and finance](#3-stock-and-finance)
4. [Exceptions](#4-exceptions)
5. [Layers: how a request flows](#5-layers)

Then [where each OOP principle is used](#6-oop-principles-in-the-code).

Notation: `<|--` inheritance, `<|..` implements an interface, `*--` composition (the part cannot exist without the whole), `-->` association, `..>` uses. `<<abstract>>` and a `*` after a method mean abstract. `-` is private, `+` is public.

## 1. Franchise, staff, clients and animals

```mermaid
classDiagram
    direction TB

    class Clinic {
        -Long id
        -String name
        -List~Location~ locations
    }
    class Location {
        -Long id
        -String name
        -String address
    }
    class Employee {
        <<abstract>>
        -Long id
        -String name
        -String email
        -String passwordHash
        -boolean active
        +getRole()* StaffRole
        +canTreatAnimals() boolean
        +canPerformSurgery() boolean
        +canDispensePrescriptionProducts() boolean
    }
    class Receptionist
    class VetGeneral {
        +canTreatAnimals() boolean
        +canDispensePrescriptionProducts() boolean
    }
    class VetSurgeon {
        +canTreatAnimals() boolean
        +canDispensePrescriptionProducts() boolean
        +canPerformSurgery() boolean
    }
    class ClinicManager
    class StaffRole {
        <<enumeration>>
        RECEPTIONIST
        VET_GENERAL
        VET_SURGEON
        CLINIC_MANAGER
    }

    class Client {
        -String id  "OWN-0001"
        -String name
        -String email
        -String phone
        -LocalDate registrationDate
    }
    class Animal {
        <<abstract>>
        -String id  "PET-0001"
        -String name
        -LocalDate dateOfBirth
        -BigDecimal weightKg
        +getSpecies()* Species
    }
    class CompanionAnimal {
        <<abstract>>
        -String microchipNumber
    }
    class Dog {
        -String breed
    }
    class Cat {
        -String breed
    }
    class Exotic {
        -String speciesName
    }
    class FarmAnimal {
        -Species livestockType
        -String earTagNumber
        -LocalDate withdrawalEndDate
        +applyWithdrawalPeriod(LocalDate, int)
        +isSafeToSell(LocalDate) boolean
    }
    class Species {
        <<enumeration>>
        DOG
        CAT
        EXOTIC
        CATTLE
        SHEEP
        PIG
        HORSE
    }
    class AuditLog {
        -LocalDateTime changedAt
        -Long actorId
        -String actorName
        -String entityType
        -Long entityId
        -String field
        -String oldValue
        -String newValue
    }

    Clinic "1" *-- "1..*" Location : has branches
    Location "1" <-- "*" Employee : works at
    ClinicManager "*" --> "1" Clinic : manages
    Employee <|-- Receptionist
    Employee <|-- VetGeneral
    Employee <|-- VetSurgeon
    Employee <|-- ClinicManager
    Employee ..> StaffRole

    Client "1" <-- "*" Animal : owner
    Animal <|-- CompanionAnimal
    Animal <|-- FarmAnimal
    CompanionAnimal <|-- Dog
    CompanionAnimal <|-- Cat
    CompanionAnimal <|-- Exotic
    Animal ..> Species
    AuditLog ..> Employee : who changed it
```

## 2. Medical

```mermaid
classDiagram
    direction TB

    class Appointment {
        -Long id  "shown as APT-0001"
        -LocalDateTime start
        -int durationMinutes
        -AppointmentType type
        -AppointmentStatus status
        +getEnd() LocalDateTime
        +overlaps(LocalDateTime, LocalDateTime) boolean
    }
    class AppointmentType {
        <<enumeration>>
        CHECKUP
        VACCINATION
        TREATMENT
        SURGERY
        FOLLOW_UP
    }
    class AppointmentStatus {
        <<enumeration>>
        SCHEDULED
        COMPLETED
        CANCELLED
        NO_SHOW
    }
    class MedicalRecord {
        -Long id
        -LocalDate date
        -BigDecimal weightKg
        -String diagnosis
        -String notes
        +addTreatment(Treatment)
    }
    class Treatment {
        <<abstract>>
        -Long id
        -LocalDate date
        -BigDecimal cost
        +canBePerformedBy(Employee) boolean
        +getDescription()* String
        +changeCost(BigDecimal)
        +isCompleted() boolean
    }
    class Vaccine {
        -String vaccineName
        -int doseNumber
        -Long vaccinationScheduleId
        -Long productId
    }
    class Medication {
        -String medicineName
        -BigDecimal dosePerKgMg
        -BigDecimal doseMg
        -int durationDays
        -Long productId
    }
    class Surgery {
        -String procedure
        -BigDecimal estimatedCost
        -SurgeryStatus status
        +canBePerformedBy(Employee) boolean
        +hasValidConsent() boolean
        +isCompleted() boolean
    }
    class SurgeryStatus {
        <<enumeration>>
        PLANNED
        COMPLETED
        CANCELLED
    }
    class ConsentForm {
        -LocalDateTime signedAt
        -boolean accepted
        +isValid() boolean
    }
    class VaccinationProtocol {
        -String vaccineName
        -Species species
        -int initialDoses
        -int weeksBetweenDoses
        -int boosterIntervalMonths
    }
    class VaccinationSchedule {
        -int dosesGiven
        -LocalDate nextDue
        -LocalDate lastDoseDate
        +calculateNextDue() LocalDate
        +recordDose(LocalDate)
        +isInPrimarySeries() boolean
    }
    class Notification {
        -NotificationType type
        -String recipient
        -String message
        -LocalDateTime sentAt
    }
    class NotificationSender {
        <<interface>>
        +send(Notification)
    }
    class ConsoleNotificationSender {
        +send(Notification)
    }
    class StockService {
        <<interface>>
        +consume(Long productId, Long locationId, int quantity)
    }
    class RecordLock {
        -Long id
        -LocalDateTime lockedAt
        -LocalDateTime expiresAt
        -long version
        +isExpired(LocalDateTime now) boolean
        +isHeldBy(Employee) boolean
    }
    class RecordLockService {
        +lockForEditing(Employee, Animal) RecordLock
        +release(Long actorId, String animalId)
        +activeLock(String animalId) Optional~RecordLock~
    }

    Appointment "*" --> "1" Animal
    Appointment "*" --> "1" Employee : vet
    Appointment "*" --> "1" Location
    Appointment ..> AppointmentType
    Appointment ..> AppointmentStatus

    MedicalRecord "*" --> "1" Animal
    MedicalRecord "0..1" --> "0..1" Appointment : visit for
    MedicalRecord "1" *-- "*" Treatment : treatments
    Treatment "*" --> "1" Employee : performedBy
    Treatment <|-- Vaccine
    Treatment <|-- Medication
    Treatment <|-- Surgery
    Surgery "1" *-- "0..1" ConsentForm
    ConsentForm "*" --> "1" Client : signedBy
    Surgery "0..1" --> "0..1" Appointment : followUp
    Surgery ..> SurgeryStatus

    VaccinationSchedule "*" --> "1" Animal
    VaccinationSchedule "*" --> "1" VaccinationProtocol
    Notification "*" --> "0..1" VaccinationSchedule : reminder for
    NotificationSender <|.. ConsoleNotificationSender
    NotificationSender ..> Notification : sends
    Treatment ..> StockService : vaccines and medicines use stock
    RecordLock "0..1" --> "1" Animal : locks the file of
    RecordLock "*" --> "1" Employee : lockedBy
    RecordLockService ..> RecordLock : creates, extends, releases
```

**Record lock.** At most one `RecordLock` row per animal (unique key on `animal_id`), so the database itself refuses a second editor. `TreatmentService` calls `RecordLockService.lockForEditing` before every change to the clinical file; the lock lasts 15 minutes from the last change, the holder can release it early, and the clinic manager can free it. Others can still read a locked file.

## 3. Stock and finance

```mermaid
classDiagram
    direction TB

    class Product {
        -Long id
        -String name
        -ProductType type
        -BigDecimal unitPrice
        -boolean prescriptionRequired
        -int withdrawalDays
        -int minimumStock
    }
    class Batch {
        -String batchNumber
        -LocalDate expiryDate
        -int quantity
        -Long version
        +isExpired(LocalDate) boolean
        +take(int)
    }
    class StockService {
        <<interface>>
        +consume(Long, Long, int)
    }
    class InventoryService {
        +consume(Long, Long, int)
    }

    class Invoice {
        -Long id
        -UUID reference
        -LocalDate issueDate
        +getStatus() InvoiceStatus
        +getTotal() BigDecimal
        +getOutstanding() BigDecimal
    }
    class InvoiceLine {
        -String description
        -int quantity
        -BigDecimal unitPrice
    }
    class Payment {
        -UUID reference
        -BigDecimal amount
        -PaymentMethod method
        -LocalDate paymentDate
    }
    class InvoiceStatus {
        <<enumeration>>
        UNPAID
        PARTIALLY_PAID
        PAID
    }
    class Estimate {
        -String description
        -BigDecimal amount
        -BigDecimal budgetAtIssue
        +isOverBudget() boolean
    }
    class Budget {
        -BigDecimal spendingLimit
    }
    class Commission {
        -CommissionRuleType ruleType
        -BigDecimal ruleValue
        -BigDecimal treatmentCost
        -BigDecimal amount
        -LocalDate paymentDate
    }
    class PaymentRule {
        <<interface>>
        +calculate(BigDecimal treatmentCost) BigDecimal
    }
    class PercentageRule {
        -BigDecimal percent
        +calculate(BigDecimal) BigDecimal
    }
    class FixedFeeRule {
        -BigDecimal fee
        +calculate(BigDecimal) BigDecimal
    }
    class Expense {
        -UUID reference
        -String description
        -BigDecimal amount
        -LocalDate expenseDate
    }

    Batch "*" --> "1" Product
    Batch "*" --> "1" Location : stored at
    StockService <|.. InventoryService

    Invoice "*" --> "1" Client
    Invoice "*" --> "1" Location
    Invoice "1" *-- "1..*" InvoiceLine
    Invoice "1" *-- "*" Payment
    Invoice ..> InvoiceStatus
    InvoiceLine "*" --> "0..1" Treatment
    InvoiceLine "*" --> "0..1" Product
    Estimate "*" --> "1" Client
    Budget "*" --> "1" Client
    Budget "*" --> "1" Clinic
    Commission "0..1" --> "1" Treatment
    Commission ..> PaymentRule : amount calculated by
    PaymentRule <|.. PercentageRule
    PaymentRule <|.. FixedFeeRule
    Expense "*" --> "1" Location
```

## 4. Exceptions

Every business error extends one abstract class that knows its HTTP status. `GlobalExceptionHandler` turns any of them into the same JSON `ErrorResponse` (status, error, message, path, field errors). The web pages show the same message at the top of the page.

```mermaid
classDiagram
    direction LR
    class RuntimeException
    class VetClinicException {
        <<abstract>>
        +getStatus()* HttpStatus
    }
    class NotFoundException { 404 }
    class ConflictException { 409 }
    class BusinessRuleException { 400 }
    class UnauthorizedActionException { 403 }

    RuntimeException <|-- VetClinicException
    VetClinicException <|-- NotFoundException
    VetClinicException <|-- ConflictException
    VetClinicException <|-- BusinessRuleException
    VetClinicException <|-- UnauthorizedActionException

    NotFoundException <|-- ResourceNotFoundException
    NotFoundException <|-- AppointmentNotFoundException
    NotFoundException <|-- MedicalRecordNotFoundException
    NotFoundException <|-- TreatmentNotFoundException
    NotFoundException <|-- VaccinationScheduleNotFoundException

    ConflictException <|-- AppointmentConflictException
    ConflictException <|-- InvalidAppointmentStateException
    ConflictException <|-- InvalidSurgeryStateException
    ConflictException <|-- RecordLockedException
    ConflictException <|-- EmailAlreadyInUseException
    ConflictException <|-- StockConflictException

    BusinessRuleException <|-- InvalidAppointmentException
    BusinessRuleException <|-- ConsentRequiredException
    BusinessRuleException <|-- InvalidVaccinationScheduleException
    BusinessRuleException <|-- InsufficientStockException
    BusinessRuleException <|-- BudgetExceededException
    BusinessRuleException <|-- CaseNotEligibleException
    BusinessRuleException <|-- InvalidPaymentRuleException

    class GlobalExceptionHandler {
        +handleVetClinic(VetClinicException) ErrorResponse
        +handleValidation(MethodArgumentNotValidException) ErrorResponse
        +handleUnexpected(Exception) ErrorResponse
    }
    GlobalExceptionHandler ..> VetClinicException : catches
```

## 5. Layers

Each feature package has the same layers. The web pages (`web` package) and the REST API call the same services, so a rule is written once and applies to both.

```mermaid
flowchart LR
    Browser["Browser<br/>(Thymeleaf pages)"] --> WebController["web.*WebController"]
    Postman["Swagger / Postman<br/>(REST API)"] --> RestController["*Controller<br/>(/api/**)"]
    Security["Spring Security<br/>login + roles"] -.checks every request.-> WebController
    Security -.-> RestController
    WebController --> Service["*Service<br/>business rules + permissions"]
    RestController --> Service
    Service --> Repository["*Repository<br/>Spring Data JPA"]
    Repository --> H2[("H2 database<br/>data/vetclinic.mv.db")]
    Service -.throws.-> Exceptions["VetClinicException subclasses"]
    Exceptions -.-> Handler["GlobalExceptionHandler<br/>→ JSON error / message on page"]
```

## 6. OOP principles in the code

| Principle | Where | What to show |
|---|---|---|
| **Inheritance** | `clientsandpatients/Animal.java` → `CompanionAnimal` → `Dog`, `Cat`, `Exotic`; `FarmAnimal` | Shared fields (name, owner, weight) live once in `Animal`; each subclass adds only what is specific (breed, microchip, ear tag). |
| | `franchise/Employee.java` → `Receptionist`, `VetGeneral`, `VetSurgeon`, `ClinicManager` | One table of staff, one login, four roles. |
| | `medical/treatment/Treatment.java` → `Vaccine`, `Medication`, `Surgery` | A medical record holds a list of `Treatment`s of any kind. |
| **Polymorphism** | `Employee.canPerformSurgery()` / `canTreatAnimals()` overridden in `VetGeneral` and `VetSurgeon` | The services ask the object "can you do this?" instead of checking the role with `if`/`switch`. |
| | `Treatment.canBePerformedBy(Employee)` overridden in `Surgery.java` | Any vet can give a vaccine; only a surgeon can operate. Same call, different answer. |
| | `Animal.getSpecies()` (abstract) | Each subclass answers for itself; vaccination protocols are chosen by species. |
| **Abstraction** | `abstract class Animal`, `Employee`, `Treatment`, `VetClinicException` | You can't create "an animal" or "a treatment" in general, only a concrete kind. |
| | Interfaces `NotificationSender`, `StockService`, `PaymentRule` | Callers depend on what something does, not how. |
| **Encapsulation** | Entities have no public setters, e.g. `Surgery.complete(...)`, `VaccinationSchedule.recordDose(...)`, `Invoice.recordPayment(...)`, `Batch.take(...)` | State only changes through methods that check the rules (e.g. a batch can never go below zero, a surgery can't be completed twice). |
| **Strategy pattern** | `finance/PaymentRule.java` with `PercentageRule` and `FixedFeeRule` | Commission is calculated by whichever rule is chosen, and a new rule needs no change to `CommissionService`. |
| **Dependency inversion** | `medical/treatment/StockService.java` (interface in the medical package) implemented by `inventory/InventoryService.java` | The medical code doesn't depend on the inventory code; Spring plugs the implementation in. |
| | `notification/NotificationSender.java` implemented by `ConsoleNotificationSender` | Reminders could be sent by email or SMS later by adding one class. |
| **Composition** | `MedicalRecord` owns its `Treatment`s; `Invoice` owns its `InvoiceLine`s and `Payment`s; `Surgery` owns its `ConsentForm` | Deleting the whole deletes the parts (`cascade = ALL`). |
| **Custom exception hierarchy** | `common/exception/VetClinicException.java` and its subclasses | Each error knows its own HTTP status (`getStatus()` is polymorphic), so one handler serves the whole app. |
