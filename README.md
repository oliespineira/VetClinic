# VetClinic

VetClinic is a Programming 2 group project for a veterinary clinic. The Spring Boot API covers clients and animals, appointments and vaccination reminders, medical treatments, stock, and billing.

**Repository:** https://github.com/oliespineira/VetClinic

Only one employee can edit an animal's medical file at a time: the first change locks it for 15 minutes, others can still read it, and the lock is released with **Finish editing**, by the clinic manager, or when it expires (see the [user guide](docs/USER_GUIDE.md#one-editor-at-a-time-record-lock)).

## Run locally

You need Java 21. The Maven wrapper downloads Maven and dependencies when building from source. H2 runs inside the app and saves its data to `data/vetclinic.mv.db`, so nothing is lost when the app stops. Delete the `data` folder to start again from the sample data.

```bash
./mvnw clean verify
java -jar target/team05_VetClinic.jar
```

On Windows use `mvnw.cmd clean verify`. If you already have the packaged JAR, run it directly with Java 21.

Open http://localhost:8080 for the web app, or [Swagger UI](http://localhost:8080/swagger-ui.html) for the REST API, and sign in with one of the sample employees in the [user guide](docs/USER_GUIDE.md).

## Documentation

- [Final report (PDF)](docs/team05_FinalReport.pdf): requirements, use cases, UML and ER diagrams, design decisions, testing summary, contributions and AI usage log.
- [User guide (PDF)](docs/team05_UserGuide.pdf): how each role logs in and what they can do.
- [Coverage report](docs/coverage/index.html): JaCoCo line coverage from `./mvnw clean verify`.
- [User guide](docs/USER_GUIDE.md): every page and what each role can do.
- [Running instructions](docs/RunningInstructions.txt): start the JAR, logins, sample data, the saved database.
- [UML class diagrams](docs/UML.md): the model as it is in the code, and where each OOP principle is used.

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
