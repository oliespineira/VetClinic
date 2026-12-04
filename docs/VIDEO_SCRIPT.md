# VetClinic – video script (team05)

Two parts: a **business pitch** for the people who would buy and use PawCare, then the **coding part** for the teachers. Timings are a guide for about 15–18 minutes in total; cut the optional steps if you run long.

| # | Part | Who could present it | Time |
|---|---|---|---|
| 1 | Business pitch | anyone | 2–3 min |
| 2 | The user: a receptionist's day | Person 1 / Person 2 | 3 min |
| 3 | Vets and surgeons | Person 2 / Person 3 | 2–3 min |
| 4 | The admin: clinic manager | Person 3 / Person 4 | 2 min |
| 5 | Integrity and security | Person 3 | 2 min |
| 6 | The code, UML and OOP | everyone, own package | 3–4 min |
| 7 | Exception handling | Person 1 | 1 min |
| 8 | Unit tests and coverage | Person 4 | 1–2 min |

The logins for each role are in the table in `docs/RunningInstructions.txt` (section 4) and `docs/USER_GUIDE.md` (section 1).

---

## Before you record

1. **Start from clean sample data.** Stop the app if it runs, then delete the `data` folder in the project.
2. **Build and test once:** `mvnw.cmd clean verify` → `BUILD SUCCESS`, `Tests run: 102, Failures: 0`. This also writes `target/team05_VetClinic.jar` and the coverage report `target/site/jacoco/index.html`.
3. **Start the app:** `java -jar target/team05_VetClinic.jar` and wait for `Started VetClinicApplication`.
4. **Use one browser window per role** so you don't log out between scenes. For example: a normal Chrome window for the receptionist, an Incognito window for the manager, and Edge or a second Chrome profile for the vet/surgeon. Each window keeps its own login.
5. Open in IntelliJ, in this order: `Employee.java`, `VetSurgeon.java`, `Treatment.java`, `Surgery.java`, `TreatmentService.java`, `AppointmentService.java`, `PaymentRule.java`, `VetClinicException.java`, `GlobalExceptionHandler.java`, `SecurityConfig.java`, `TreatmentServiceTest.java`.
6. Open `docs/UML.md` on GitHub (the diagrams are drawn there) or in IntelliJ with the Mermaid plugin.
7. Have a terminal ready for the `curl` lines in scene 5, or Postman with Basic Auth.

---

## Part 1 – Business pitch (2–3 min)

**Slide or screen: the PawCare sign-in page.**

> **The problem.** A veterinary group with several branches runs on paper diaries, spreadsheets and phone calls. Two vets get booked for the same slot. Owners forget boosters. Nobody knows which vaccine batch expires next week. Bills are calculated by hand, and when a price changes nobody knows who changed it.
>
> **Our solution: PawCare.** One web application for the whole clinic group: every branch, every role, every animal.
>
> **Who it is for.**
> - **Receptionists** register owners and pets, book appointments and take payments.
> - **Vets** keep the medical history, give vaccines and medication.
> - **Surgeons** plan and complete operations, with the owner's consent on file.
> - **The clinic manager** sees the money, manages staff and checks every sensitive change.
>
> **What it does for you.**
> - **No double bookings.** The system refuses to give a vet or an animal two appointments at once, and surgery can only be booked with a surgeon.
> - **Fewer missed vaccinations.** Owners get an automatic reminder a week before each vaccine is due, every year.
> - **Safe stock.** Each dose is taken from the batch that expires first; expired stock is never used, and products running low are flagged for reorder.
> - **Correct doses.** Medication is calculated from the weight measured at the visit.
> - **Billing that adds up.** Invoices are built from completed treatments and products, with partial payments, client budgets, estimates and vet commissions.
> - **Accountability.** Every change to a cost, consent, budget or staff account is in an audit log: who, when, before and after.
> - **Secure by design.** Staff only see what their role allows, passwords are encrypted, and nothing is lost when the server restarts.
>
> **Why PawCare.** It is one system instead of five, it works in any browser with nothing to install for staff, and every rule a clinic depends on is enforced by the software, not left to memory.

**Transition:** "Let's see a normal day at the clinic."

---

## Part 2 – The coding part

### Scene 2 – The user: a receptionist's day (3 min)

**Window: receptionist.**

1. Open http://localhost:8080. You land on **Sign in**. Log in as the receptionist.
   - *Say:* "The menu only shows what a receptionist needs. There is no Finance, Staff or Audit log."
2. **Dashboard:** today's appointments and products to reorder.
3. **Clients → New client.** Click **Register client** with only a name first.
   - *Say:* "Validation: an owner needs an email or a phone, otherwise reminders can't reach them." The error appears at the top.
   - Fill in an email and register. The client gets an id like `OWN-0002`.
4. On the client page, **Add a patient**: a dog with a name, date of birth and breed → `PET-0002`.
   - Optional: show the **Farm** option needs an ear tag number.
5. **Appointments → Book an appointment.** Pick the new dog, the general vet, type **Surgery** → **Book**.
   - Error: *"Surgery appointments need a surgeon, but … is VET_GENERAL."*
   - Change the type to **Checkup** → booked as `APT-0001`. The panel on the right shows the vet's day.
   - Now pick **Rex** with the same vet and an overlapping time (e.g. 15 minutes later) → *"Vet … already has appointment APT-0001 …"*. Back-to-back times are allowed.
6. **Vaccinations:** create a protocol "Rabies, Dog, 1 dose, booster every 12 months".
   - Open **Rex**, **Add to a schedule** with the first dose due in a few days.
   - Back on **Vaccinations**, click **Send due reminders now** → "1 reminder sent", and the message appears under **Reminders sent** (and in the console).
   - *Say:* "In production this runs every morning at 08:00, one week before the due date."

### Scene 3 – Vets and surgeons (2–3 min)

**Window: general vet.**

1. Open the new dog's page → **Open a visit**: weight 12.5 kg, diagnosis, link it to `APT-0001`.
2. **Give a vaccine**: Rabies from stock → *"One dose taken from stock."*
3. **Give medication**: Amoxicillin, 10 mg per kg, 7 days → *"Amoxicillin 125.00 mg"*.
   - *Say:* "10 mg × 12.5 kg: the dose comes from the weight at this visit."
4. Open **Rex**, open a visit, **Give a vaccine** with the Rabies schedule selected → the schedule moves to next year.
5. *Point out:* there is no **Plan a surgery** button for a general vet.

**Window: surgeon** (log out and in as the surgeon, or use another window).

6. On Rex's visit, **Plan a surgery** (e.g. "Remove a skin lump", €300).
7. Try **Complete surgery** right away → *"Surgery … has no signed consent form from the owner."*
8. **Owner signs consent** (the receptionist can do this too) → **Complete surgery** with a final cost of €320 → *"Surgery completed. Follow-up APT-0002 booked."*
   - *Point out:* the general vet's vaccine on this visit has no **Change cost** button for the surgeon. Vets can only change the cost of their own cases.

### Scene 4 – The admin: clinic manager (2 min)

**Window: manager.**

1. The menu now has **Finance**, **Staff accounts** and **Audit log**.
2. **Audit log:** the surgery's consent (— → ACCEPTED), cost (300 → 320) and status (PLANNED → COMPLETED), each with who and when.
3. **Staff accounts:** create an account (e.g. a new receptionist).
   - *Say:* "Staff can't sign up themselves. Only the manager creates accounts and picks the role."
   - Optional: **Deactivate** that account, then try to log in with it in another window → **Wrong email or password**.
4. **Finance:** monthly figures (invoiced, collected, commissions, expenses, net cash) and **Record an expense**.
5. Optional, billing: as receptionist, on Jane Doe's page **Issue invoice** for Rex's treatments, then record a partial payment. The invoice shows paid and outstanding.

### Scene 5 – Integrity and security (2 min)

"Can someone just log in without an account?"

1. In a fresh Incognito window open http://localhost:8080/clients → you are sent to **Sign in**. Every page needs a login.
2. Log in with an email that doesn't exist, then with a real email and a wrong password → both show **Wrong email or password** (it doesn't reveal which accounts exist).
3. As the receptionist, type http://localhost:8080/staff in the address bar → **"This page is not for your role"** (403). Same for `/finance`, `/audit` and `/h2-console`.
4. The REST API, in a terminal (use the logins from the table):
   ```powershell
   curl.exe -i http://localhost:8080/api/clients
   ```
   → `401 Unauthorized`. With the receptionist's login (`-u email:password`) it returns the clients, and `/api/audit` returns `403 Forbidden`.
5. **Passwords are never stored in plain text.** As the manager open http://localhost:8080/h2-console. JDBC URL: `jdbc:h2:file:./data/vetclinic`, user `sa`, empty password → `SELECT name, email, password_hash FROM employee;` → every password is a BCrypt hash (`$2a$10$…`).
   - *Say:* "Only the manager can open this console; for everyone else it's a 403."
6. **Nothing is lost on restart:** stop the app (Ctrl+C), start it again, refresh. The new client, the appointments and the audit log are still there. (If a page had a form open, PawCare asks you to sign in again.)

### Scene 6 – The code, UML and OOP (3–4 min)

**Project structure** (IntelliJ, `src/main/java/com/example/vetclinic`): one package per area, and each package has the same layers.

| Package | What it holds |
|---|---|
| `clientsandpatients` | Clients and the animal hierarchy |
| `franchise` | Clinic, locations, the employee hierarchy and staff accounts |
| `medical.appointment` | Booking with overlap and surgeon checks |
| `medical.treatment` | Medical records, vaccines, medication, surgery, consent |
| `medical.vaccination` | Protocols and schedules |
| `notification` | Reminders, sent through an interface |
| `inventory` | Products, batches, stock taken first-expiry-first |
| `finance`, `reporting` | Invoices, payments, budgets, commissions, reports |
| `audit`, `security`, `common.exception` | Audit log, login and roles, shared errors |
| `web` | The Thymeleaf pages, which call the same services as the REST API |

Show the layers diagram in `docs/UML.md` section 5: *controller → service (all business rules) → repository → H2*.

**UML:** scroll through `docs/UML.md`: franchise and animals, medical, stock and finance, exceptions.

**OOP, with the code open** (more in the table in `docs/UML.md` section 6):

- **Inheritance + abstraction:** `Employee.java` is `abstract`, with `Receptionist`, `VetGeneral`, `VetSurgeon` and `ClinicManager` extending it. Same for `Animal` and `Treatment`.
- **Polymorphism:** `Employee.canPerformSurgery()` returns `false`, and `VetSurgeon.java` overrides it to return `true`. `Surgery.canBePerformedBy()` overrides `Treatment.canBePerformedBy()`. In `TreatmentService.planSurgery` the service just asks the object; there is no `if (role == SURGEON)`.
- **Encapsulation:** entities have no setters. `Surgery.complete(...)`, `Batch.take(...)` and `VaccinationSchedule.recordDose(...)` are the only ways to change state, and they check the rules.
- **Interfaces / Strategy:** `PaymentRule.java` with `PercentageRule` and `FixedFeeRule` (commissions). `NotificationSender` with `ConsoleNotificationSender` (reminders could go by email by adding one class).
- **Dependency inversion:** `medical/treatment/StockService.java` is an interface owned by the medical package and implemented by `InventoryService`.
- **Business rules in the service:** `AppointmentService.book` → `requireRightVet` + `checkForConflicts`. `TreatmentService.changeCost` → only your own case, the manager any case, and every change audited.

### Scene 7 – Exception handling (1 min)

1. `common/exception/VetClinicException.java`: `abstract`, with `abstract HttpStatus getStatus()`.
2. Subclasses: `NotFoundException` 404, `ConflictException` 409, `BusinessRuleException` 400, `UnauthorizedActionException` 403. Feature-specific ones extend those, e.g. `AppointmentConflictException`, `ConsentRequiredException`, `InsufficientStockException` (diagram 4 in `docs/UML.md`).
3. `GlobalExceptionHandler.java`: one `@ExceptionHandler(VetClinicException.class)` turns any of them into the same JSON `ErrorResponse`. Validation errors (`@Valid`) list the bad fields, and anything unexpected becomes a 500 without leaking a stack trace.
4. Show one response in Swagger or curl, e.g. a negative weight:
   `{"status":400,"error":"Bad Request","message":"Validation failed","fieldErrors":{"weightKg":"must be greater than 0"}}`
5. *Say:* "In the web pages the same exception message is shown at the top of the page; you saw it when we double-booked."

### Scene 8 – Unit tests and coverage (1–2 min)

1. Run `mvnw.cmd test` (or right-click `src/test/java` → Run All Tests in IntelliJ) → **102 tests, 0 failures**.
2. Open `TreatmentServiceTest.java`. The names read like rules:
   - `planSurgery_byGeneralVet_isRejectedAsForbidden`
   - `completeSurgery_withoutConsent_isRejected`
   - `recordMedication_calculatesDoseFromRecordedWeight`
   - `changeCost_ofAnotherVetsCase_isRejectedAsForbidden`
   - *Say:* "We use Mockito, so the service is tested on its own without a database, and each test checks one rule."
3. Others worth a mention: `AppointmentServiceTest` (overlaps, back-to-back, surgeon only), `VaccinationScheduleTest` (booster dates), `ReminderServiceTest` (one week before, never twice), `InventoryServiceTest` (first-expiry-first, never below zero), `PaymentRuleTest` (Strategy), `EmployeeServiceTest` (only the manager hires).
4. Open `target/site/jacoco/index.html`: the business packages (finance, treatment, appointment, vaccination, inventory) are the most covered. The total is pulled down by the web page controllers, which we tested by hand in the browser.

**Closing line:** "PawCare: one system for the whole clinic, with every rule enforced, tested and recorded. Thank you."
