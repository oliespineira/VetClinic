# VetClinic – User Guide

VetClinic is used in the browser. Start the application (see `RunningInstructions.txt`) and open **http://localhost:8080**. Everything you enter is saved, so it is still there after a restart.

The same features are also available as a REST API for testing (Swagger UI, Postman or curl), described at the end of each section.

## 1. Logging in

Open http://localhost:8080. You are sent to the **Sign in** page. Log in with your email and password. Your role decides which pages and buttons you see.

| Role | Email | Password |
|---|---|---|
| Receptionist | reception@pawcare.example | reception123 |
| General vet | vet@pawcare.example | vet123 |
| Surgeon | surgeon@pawcare.example | surgeon123 |
| Clinic manager | manager@pawcare.example | manager123 |

To switch role, open the account menu (top right) and log out, then sign in with another account. **My account** in the same menu lets you change your own password.

**API:** every request needs the same email and password with HTTP Basic authentication.
- **Swagger UI:** http://localhost:8080/swagger-ui.html → **Authorize** → log in → **Try it out** on any endpoint.
- **Postman:** Authorization tab → Type: Basic Auth → enter email and password.
- **curl:** `curl -u vet@pawcare.example:vet123 http://localhost:8080/api/medical-records/1`

If the login is missing or wrong, the API answers **401 Unauthorized**. If you are logged in but your role is not allowed to do something, it answers **403 Forbidden** with a message explaining why. In the browser, the same message appears at the top of the page.

## 2. The pages

| Page | What it is for | Who sees it |
|---|---|---|
| **Dashboard** | Today's appointments and products that need reordering | Everyone |
| **Clients** | Search clients, register a new one, open a client | Everyone |
| Client page | Contact details, the client's animals (**Add a patient**), and **Billing**: estimates, invoices, payments and budget | Everyone (budget: manager) |
| Animal page | The patient file: weight, **Open a visit**, the medical history with every treatment, vaccination schedules and appointments | Everyone (treatments: vets) |
| **Appointments** | The day's appointments per vet, **Book an appointment**, reschedule, complete, mark as no-show, cancel | Everyone |
| **Vaccinations** | Vaccinations due soon, reminders already sent, **Send due reminders now**, vaccination protocols | Everyone |
| **Stock** | Stock per product, **Record a delivery**, add a product to the catalogue | Everyone |
| **Finance** | Monthly figures, vet commissions, **Record an expense** | Clinic manager |
| **Staff accounts** | Create accounts, reset passwords, deactivate staff who left | Clinic manager |
| **Audit log** | Who changed which cost, budget, approval or account, when, and from what to what | Clinic manager |

## 3. What each role can do

### Receptionist
- Register clients and their animals, and update contact details.
- Book, reschedule and cancel appointments. The system rejects overlapping appointments for the same vet or animal, and surgery appointments can only be booked with a surgeon.
- Record the owner's answer to a planned surgery on the animal page (**Owner signs consent** / **Owner refuses**). The answer and who recorded it go in the audit log.
- Give out **over-the-counter** products (e.g. a flea collar) during a visit. Prescription-only products are rejected.
- Give estimates, issue invoices for completed treatments, sell OTC products, and record payments.
- Cannot write medical records, perform treatments or change costs.

### General vet
Everything a vet needs during a visit, except surgery. On the animal page:
- **Open a visit**: a medical record with the weight measured today (it becomes the animal's current weight), diagnosis and notes.
- **Give a vaccine**: takes one dose from stock (the batch that expires first) and moves the animal's vaccination schedule to the next due date.
- **Give medication**: the dose is calculated from the weight recorded at the visit (dose per kg × weight).
- **Change cost** of a treatment: only on **your own cases** (treatments you performed). Every change is recorded in the audit log.
- Cannot plan or perform surgery.

**API:** `POST /api/medical-records`, `GET /api/medical-records?animalId=PET-0001`, `POST /api/medical-records/{id}/vaccines`, `POST /api/medical-records/{id}/medications`, `PUT /api/treatments/{id}/cost`.

#### One editor at a time (record lock)
Only one employee can change an animal's medical file at a time.
- **Start editing** on the animal page (or simply open a visit or give a treatment) locks the file for you for **15 minutes**. Every change you save adds another 15 minutes.
- While you hold it, a green bar says until when. Press **Finish editing** when you are done, so a colleague can take over.
- Anyone else who opens the file sees an orange bar: *"This patient's record is currently being edited by Dr. Carlos Ruiz (since 10:30, until 10:45)…"*. They can **read** the whole file, but the forms that change it are hidden, and a change sent from a page opened earlier is refused with the same message (409).
- If someone forgets to finish, the lock **expires** after 15 minutes and the next person who edits takes it over. The clinic manager can also **Release lock** straight away (this is written to the audit log).
- Recording the owner's consent and correcting a cost do not need the lock: they are approvals rather than clinical notes, and both are audited.

Why others can still read a locked file: reading cannot overwrite anyone's work, and the front desk or another vet may need the history (allergies, the last vaccine) at once. Only changes are blocked.

**API:** `GET /api/animals/{id}/record-lock` (who holds it; 204 if nobody), `POST` to take it, `DELETE` to release it.

### Surgeon
Everything a general vet can do, plus surgery:
- **Plan a surgery** inside a visit, with the procedure and estimated cost.
- **Complete surgery** with the final cost and a date for the follow-up. This only works once the owner has signed consent, and only the surgeon who planned it can complete or cancel it. Completing it books the follow-up appointment with the same surgeon.
- **Cancel surgery** while it is still planned.

**API:** `POST /api/medical-records/{id}/surgeries`, `POST /api/surgeries/{id}/consent` with `{"accepted": true}`, `POST /api/surgeries/{id}/complete`, `POST /api/surgeries/{id}/cancel`.

### Clinic manager
- Everything on the **Finance**, **Staff accounts** and **Audit log** pages.
- Correct the cost of any treatment (vets can only correct their own).
- Set client budgets, record vet commissions and operating expenses, and see the monthly report.
- Create staff accounts (the role decides what the person can do), reset a forgotten password, or deactivate someone who left. A manager cannot deactivate their own account.

**API:** `GET /api/audit` (newest first), `GET /api/audit/Surgery/1` (history of one record), `/api/employees`, `GET /api/inventory/locations/{locationId}/low-stock`.

## 4. Common errors
| Status | Meaning | Example |
|---|---|---|
| 400 | A rule or field is invalid | Completing a surgery without consent; negative weight; a surgery appointment with a general vet |
| 401 | Not logged in, or wrong password | Missing `-u email:password` |
| 403 | Your role cannot do this | A general vet planning a surgery; a vet changing another vet's case |
| 404 | The record does not exist | `GET /api/medical-records/999` |
| 409 | Conflict with the current state | Overlapping appointment; completing a cancelled surgery; another vet is editing the patient's record |

## 5. Appointments, vaccinations and reminders

### Appointments
1. Open **Appointments** and pick a day: you see each vet's appointments, so free slots are easy to spot.
2. **Book an appointment**: choose the animal, the vet, the location, the start time, the length (up to 8 hours) and the type (check-up, vaccination, treatment, surgery or follow-up).
3. Each appointment gets a reference such as `APT-0001`. From the list you can **Reschedule** it, mark it **completed** or **no-show**, or **cancel** it. Only a scheduled appointment can be changed.

Rules: a vet or an animal cannot have two appointments at the same time (back-to-back is fine, e.g. 10:00–10:30 and 10:30–11:00), cancelled or no-show appointments free their slot again, receptionists and managers cannot be booked as the vet, and surgery appointments need a surgeon.

**API:** `POST /api/appointments`, `GET /api/appointments?vetId=…` or `?animalId=…`, `PUT /api/appointments/{reference}/reschedule`, `POST /api/appointments/{reference}/cancel` (also `/complete`, `/no-show`).

### Vaccinations
- A **protocol** is the rule for one vaccine and one species, e.g. "Rabies for dogs: 1 dose, then a booster every 12 months" or "DHPP: 3 doses 3 weeks apart, then a yearly booster". Four come with the sample data (Rabies and DHPP for dogs, Rabies and FVRCP for cats); create more on the **Vaccinations** page.
- On the animal page, **Add schedule** puts the animal on one protocol, and **Add all** puts it on every protocol for its species.
- When a vet gives the vaccine during a visit, the schedule moves forward on its own: during the first doses by the weeks between doses, after that by the booster interval. A dose given at another clinic can be recorded with **Given elsewhere**.

### Reminders
- Every morning at 08:00 the system sends the owner a reminder **one week before** a vaccination is due, once per due date. The next reminder comes automatically when the next dose gets close, so rabies boosters are reminded every year.
- A vaccination that is already overdue and never got a reminder gets one "overdue" reminder.
- Reminders are written to the application log (console) and listed under **Reminders sent**. **Send due reminders now** runs the check straight away, which is handy for a demo.

**API:** `POST /api/vaccinations/protocols`, `POST /api/vaccinations/schedules`, `POST /api/vaccinations/schedules/{id}/doses`, `GET /api/notifications`, `POST /api/notifications/reminders/run`.

## 6. Clients, animals and stock

### Clients and animals
- **Clients → New client**: name plus an email or a phone number. Clients get an id such as `OWN-0001`.
- On the client page, **Add a patient**: a dog or cat (breed), an exotic animal (species name), or a farm animal (livestock type and ear tag number, which is required). Dogs, cats and exotics can have a 15-digit microchip number; farm animals use the ear tag instead. Animals get an id such as `PET-0001`. One client can have many animals.
- The animal's weight is updated at every visit; medication doses use the weight from that visit.
- After a farm animal is given a medicine with a withdrawal period, its page shows a notice until it is **safe to sell** again.

### Stock
- The **Stock** page shows usable units per product and location and marks products below their minimum as **Reorder** (also shown on the dashboard).
- **Record a delivery** adds a batch with its batch number and expiry date. **Add a product to the catalogue** creates a new product with its price, minimum stock and whether it needs a prescription.
- When a vaccine or medicine is given, stock is taken from the batch that **expires first**. Expired batches are never used, and stock can never go below zero: if there is not enough, the treatment is refused.

**API:** `/api/clients`, `/api/animals`, `/api/inventory`.

## 7. Invoices, payments and reports

### Receptionist

- Use `POST /api/estimates` with `clientId`, `description`, and `amount` to quote work. Check `overBudget` before proceeding.
- Issue an invoice with `POST /api/invoices`. Send the client ID, a new UUID as `reference`, and either `treatmentIds`, `products`, or both. Each product entry includes `productId` and `quantity`. The invoice uses completed treatment costs and the inventory unit price for OTC products.
- Send `amount`, `method` (`CASH`, `CARD`, or `BANK_TRANSFER`), and a new UUID as `reference` to `POST /api/invoices/{id}/payments`. Keep that reference if a request is retried. A repeated reference returns 409 and the original payment stays on the invoice.
- See `GET /api/invoices/{id}` for the line totals, amount paid, and outstanding amount, or use `GET /api/invoices?clientId=OWN-0001` to find an invoice.

### Clinic manager

- Use `PUT /api/budgets/{clientId}` with `limit` to set the maximum total for a new invoice for that client at your clinic.
- Use `POST /api/commissions` with `treatmentId`, `ruleType`, and `value` to record a payout on a completed vet treatment. `PERCENTAGE` uses a rate from 0 to 100. `FIXED_FEE` uses an amount in euros.
- Use `POST /api/expenses` with `locationId`, `reference` (a UUID), `description`, `amount`, and `date` to record a clinic expense.
- Open `GET /api/reports/dashboard` for current-month figures, outstanding invoices, and low stock. Use `GET /api/reports/monthly?month=2026-12` to review a specific month.

### Try a partial payment

1. Complete a €300 treatment for `PET-0001`. Copy the treatment ID from the response.
2. As receptionist, send the following body to `POST /api/invoices`. Replace `1` with the treatment ID.

   ```json
   {"clientId":"OWN-0001","reference":"ed726490-b5eb-4bc4-86bc-c189b173da91","treatmentIds":[1]}
   ```

3. Send this payment to `POST /api/invoices/{id}/payments` using the ID of the new invoice.

   ```json
   {"reference":"165739c4-5c0b-464c-b922-c4e83664e771","amount":250.00,"method":"CARD"}
   ```

4. The invoice shows €250 paid and €50 outstanding. Use new UUIDs for new invoices and payments.
