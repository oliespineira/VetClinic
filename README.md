# VetClinic

VetClinic is a Programming 2 group project for a veterinary clinic. The Spring Boot API covers clients and animals, appointments and vaccination reminders, medical treatments, stock, and billing.

## Run locally

You need Java 21. The Maven wrapper downloads Maven and dependencies when building from source. H2 runs inside the app and resets when the app stops.

```bash
./mvnw clean verify
java -jar target/VetClinic-0.0.1-SNAPSHOT.jar
```

On Windows use `mvnw.cmd clean verify`. If you already have the packaged JAR, run it directly with Java 21.

Open [Swagger UI](http://localhost:8080/swagger-ui.html) and sign in with one of the sample employees in the [user guide](docs/USER_GUIDE.md). See the [running instructions](docs/RunningInstructions.txt) for the sample medical and billing flows.

## Finance endpoints

| Action | Endpoint | Role |
| --- | --- | --- |
| Create an estimate | `POST /api/estimates` | Receptionist |
| Set a client's budget | `PUT /api/budgets/{clientId}` | Clinic manager |
| Issue an invoice for treatments or OTC products | `POST /api/invoices` | Receptionist |
| Find invoices by client | `GET /api/invoices?clientId=OWN-0001` | Receptionist or clinic manager |
| Record a partial or full payment | `POST /api/invoices/{id}/payments` | Receptionist |
| Record a vet commission | `POST /api/commissions` | Clinic manager |
| Record a clinic expense | `POST /api/expenses` | Clinic manager |
| View the dashboard or a monthly report | `GET /api/reports/dashboard` or `GET /api/reports/monthly?month=YYYY-MM` | Clinic manager |

An estimate of €450 shows a warning if the client budget is €400. After a manager raises the limit to €450, a receptionist can bill a €300 surgery and a €150 medication. Recording a €250 payment leaves €200 outstanding. The [finance report section](docs/FINANCE_REPORT.md) explains the calculation and how it is tested.

## Tests and coverage

Run `./mvnw clean verify` for the JUnit tests, executable JAR, and JaCoCo report. Open `target/site/jacoco/index.html` for coverage.
