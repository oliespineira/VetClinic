# VetClinic – User Guide

## 1. Logging in
VetClinic is a REST API. Every request is made as a logged-in employee using HTTP Basic authentication (email and password). Your role is determined by your employee type and decides what you can do.

| Role | Email | Password |
|---|---|---|
| Receptionist | reception@pawcare.example | reception123 |
| General vet | vet@pawcare.example | vet123 |
| Surgeon | surgeon@pawcare.example | surgeon123 |
| Clinic manager | manager@pawcare.example | manager123 |

- **Postman:** Authorization tab → Type: Basic Auth → enter email and password.
- **curl:** `curl -u vet@pawcare.example:vet123 http://localhost:8080/api/medical-records/1`

If the login is missing or wrong, the API answers **401 Unauthorized**. If you are logged in but your role is not allowed to do something, it answers **403 Forbidden** with a message explaining why.

## 2. What each role can do

### Receptionist
- Book, reschedule and cancel appointments. The system rejects overlapping appointments for the same vet or animal. (`/api/appointments`)
- Record the owner's consent for a surgery: `POST /api/surgeries/{id}/consent` with `{"accepted": true}`
- Give out **over-the-counter** products (e.g. flea shampoo) during a visit. Prescription-only products are rejected.
- Issue invoices for completed treatments, sell OTC products, and record payments.
- Cannot write medical records, perform treatments or change costs.

### General vet
Everything a vet needs during a visit, except surgery:
- Open a medical record for a visit: `POST /api/medical-records` with the animal and its weight
- View a record or an animal's full history: `GET /api/medical-records/{id}`, `GET /api/medical-records?animalId=PET-0001`
- Give a vaccine: `POST /api/medical-records/{id}/vaccines`. This automatically moves the animal's vaccination schedule to the next due date.
- Prescribe medication: `POST /api/medical-records/{id}/medications`. The dose is calculated from the weight recorded at the visit (dose per kg × weight).
- Correct the cost of a treatment: `PUT /api/treatments/{id}/cost`. The change is recorded in the audit log.
- Cannot plan or perform surgery.

### Surgeon
Everything a general vet can do, plus surgery:
- Plan a surgery: `POST /api/medical-records/{id}/surgeries` with the procedure and estimated cost
- Complete it: `POST /api/surgeries/{id}/complete` with the final cost and a date for the follow-up. This only works once the owner's consent has been signed. Completing it automatically books the follow-up appointment with the same surgeon.
- Cancel a planned surgery: `POST /api/surgeries/{id}/cancel`

### Clinic manager
- View the audit log, i.e. who changed which cost or surgery status, when, and from what to what:
    - All changes, newest first: `GET /api/audit`
    - History of one record: `GET /api/audit/Surgery/1`
- Set client budgets, record vet commissions and operating expenses, and open the clinic dashboard and monthly report.
- View low-stock products by location with `GET /api/inventory/locations/{locationId}/low-stock`.

## 3. Common errors
| Status | Meaning | Example |
|---|---|---|
| 400 | A rule or field is invalid | Completing a surgery without consent; negative weight |
| 401 | Not logged in, or wrong password | Missing `-u email:password` |
| 403 | Your role cannot do this | A general vet planning a surgery |
| 404 | The record does not exist | `GET /api/medical-records/999` |
| 409 | Conflict with the current state | Overlapping appointment; completing a cancelled surgery |

## 4. [TODO Person 2: vaccination schedules and reminders]
## 5. [TODO Person 1: clients, animals and inventory]
## 6. Invoices, payments and reports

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
