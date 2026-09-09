# PhysioCare API

A REST backend for a real physiotherapy clinic (**Alfiari**, San Juan del Río, México), built to replace paper-based patient records and manual phone-based scheduling with a secure, role-based digital system.

Originally developed as a capstone project, then extended past the academic deliverable into a portfolio-grade backend: full integration test suite, RBAC-secured endpoints, and a documented Postman collection covering all 39 endpoints.

## Stack

- **Java 25** / **Spring Boot 4.1.0**
- **Spring Data JPA** + **Hibernate** (PostgreSQL, hosted on [Neon](https://neon.tech))
- **Spring Security** — stateless JWT authentication, method-level authorization (`@PreAuthorize`)
- **Maven**
- **JUnit 5** + **MockMvc** — full integration test suite (no mocked security layer; tests hit real HTTP endpoints with real JWTs or programmatic authentication)

## Architecture highlights

### Role-based access control (RBAC)

Three roles — `ADMIN`, `FISIOTERAPEUTA`, `PACIENTE` — with granular, resource-level authorization, not just role checks:

- A physiotherapist can only view a patient's clinical record if they actually have an appointment with that patient (validated against the `Cita` table, not a static assignment field).
- A patient can only manage their own appointments and view their own data.
- Attendance and payment updates on an appointment require the *specific* physiotherapist assigned to that appointment — not just any physiotherapist (unlike appointment *confirmation*, which is an administrative task any physiotherapist or admin can perform).
- Clinical evolution notes (SOAP methodology) are always signed by the authenticated user — a physiotherapist can never submit a note on another colleague's behalf.

### Key business rules

- **Double-booking prevention**: a physiotherapist cannot have two overlapping appointments, enforced at the service layer on both creation and rescheduling.
- **One clinical record per patient**: enforced as a strict 1:1 relationship, created automatically the moment a patient registers (whether self-registered or created by staff) — no manual step required, no window where a patient exists without a record.
- **SOAP notes**: evolution notes require all three fields (Subjective, Objective, Treatment Plan) — no partial notes.
- **Manual payment tracking**: appointments carry attendance and payment state directly (no external payment gateway — a deliberate scope decision made with the clinic owner during requirements gathering).

### Error handling

A global exception handler maps domain exceptions to consistent HTTP responses (404 for missing resources, 409 for scheduling conflicts, 422 for business rule violations, 401/403 for auth failures), with a uniform JSON error shape across the API.

## Modules

| Module | Covers |
|---|---|
| **Auth & Users** | JWT login, public patient self-registration, BCrypt password hashing, role-based access, self-service password change |
| **Clinical Records** | One clinical record per patient (auto-created), SOAP evolution notes, paginated note history |
| **Treatment Plans** | Treatment tracking with lifecycle states (`ACTIVO`, `FINALIZADO`, `SUSPENDIDO`) |
| **Scheduling** | Real-time appointment booking, double-booking prevention, attendance and manual payment tracking, reminder queue (channel validated, dispatch not yet implemented — see Known Limitations) |

## Getting started

### Prerequisites

- JDK 25
- Maven
- A PostgreSQL database (this project was built against [Neon](https://neon.tech), but any Postgres instance works)

### Environment variables

The app reads all sensitive configuration from environment variables — nothing is hardcoded in `application.properties`:

| Variable | Description |
|---|---|
| `DB_URL` | Full JDBC connection string (e.g. `jdbc:postgresql://<host>/<db>?user=...&password=...&sslmode=require`) |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `JWT_SECRET` | Base64-encoded signing key for JWTs (256+ bits recommended) |
| `PHYSIOCARE_ADMIN_BOOTSTRAP_PASSWORD` | *(optional)* Password for the initial admin account, seeded automatically on first run. If omitted, a random temporary password is generated and printed once to the startup log. |

### Run locally

```bash
mvn spring-boot:run
```

On first run (empty database), an initial `ADMIN` user is seeded automatically (username `admin` by default, configurable via `physiocare.admin.bootstrap.username`).

### Run the test suite

```bash
mvn test
```

The integration test suite (`src/test/java/.../integration/`) covers all four core domains — Patient, Appointment, Clinical Record/Notes, and Auth — with real HTTP requests via MockMvc, business rule enforcement, and RBAC edge cases (owner vs. non-owner, assigned vs. non-assigned physiotherapist). No hardcoded credentials: tests read from the same environment variables as the running app.

## API documentation (Postman)

A full Postman collection is included in [`postman/`](./postman), covering all 39 endpoints across 10 controllers, organized by domain with example request bodies and inline notes on authorization rules for each endpoint.

1. Import `postman/physiocare-postman-collection.json`
2. Import `postman/physiocare-postman-environment.example.json` and rename/duplicate it locally with your own credentials (never commit real credentials — the `.example` file ships with empty/placeholder values by design)
3. Run the **Auth** and **Fisioterapeutas** folders first — later requests depend on the tokens and IDs they capture automatically via test scripts

## Known limitations / scope decisions

These were deliberate scope decisions made during requirements gathering with the clinic owner, not oversights:

- **No automated reminder dispatch** — the `Recordatorio` entity validates channel and tracks `PENDIENTE` status, but there's no scheduler wired up to actually send email/SMS/WhatsApp notifications yet.
- **No payment gateway integration** — payments are recorded manually by staff; bank/SPEI integration was explicitly ruled out during scoping.
- **No self-service password recovery** — users can change their password if they know the current one, but there's no "forgot password" flow yet. Planned for the eventual production deployment.
- **Frontend not wired up** — a JavaFX prototype exists for the original desktop version; a web frontend consuming this API is a separate, upcoming project.

## Project status

Backend feature-complete for portfolio purposes: all core modules implemented, RBAC enforced end-to-end, full integration test coverage, documented API. Production deployment for the clinic (with the items above addressed) is a planned follow-up phase.
