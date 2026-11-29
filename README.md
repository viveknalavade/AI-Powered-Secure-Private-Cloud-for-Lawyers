# AI-Powered Secure Private Cloud for Lawyers

A completely new Java application. **Current milestone: Phase 14 security regression testing and final integration.** Review submission remains blocked until a real completed-case workflow exists. No old project was read, converted, modified, or reused.

## What is working

- Java 21 / Spring Boot 3.5.16 Maven backend with an embedded Tomcat server.
- MySQL Connector/J, Spring Data JPA / Hibernate, and a Hikari connection pool.
- `GET /api/health` runs `SELECT 1` against the configured MySQL database.
- HTML5, Bootstrap 5, custom CSS, and JavaScript frontend using Fetch.
- The frontend is packaged into the backend JAR and served from the same origin.
- Unit tests cover the health response, database failure, and an unexpected query result.
- User, Client, Lawyer, and Admin entities and String-ID Spring Data repositories.
- Versioned Flyway migration, MySQL constraints, validation, and transaction-safe prefixed ID generation.

Open **http://localhost:8080/pages/auth.html**. Clients can discover/filter/compare lawyers, lawyers can edit their professional profiles, and admins can verify profiles. See [the Phase 4 guide](docs/phase-4.md) for discovery, reviews and current case-dependent limits, and [the Phase 3 guide](docs/phase-3.md) for authentication and administrator setup. Clients can submit a case to their chosen lawyer and track it in My Cases. See [the Phase 5 guide](docs/phase-5.md). Clients can upload and download encrypted evidence from their case page. See [the Phase 6 guide](docs/phase-6.md) for document security, required key/storage configuration and backups. Lawyers can review assigned cases, download evidence, and accept/reject with client-visible history. See [the Phase 7 guide](docs/phase-7.md). AI case insights are implemented for the assigned lawyer and client. Live generation requires a private provider key. [Gemini free-tier setup](docs/gemini-setup.md) is available for synthetic project testing; see [the Phase 8 guide](docs/phase-8.md).

Assigned lawyers can now prepare encrypted document indexes and ask questions with verified source excerpts. See [Phase 9 usage, API, and limits](docs/phase-9.md).

Lawyers and clients now have Meetings pages, including online/offline scheduling, client acceptance and reschedule requests. See [Phase 10 usage and rules](docs/phase-10.md).

Clients and lawyers now receive private in-app case and meeting notifications, with an unread badge and inbox. See [Phase 11 usage](docs/phase-11.md).

Administrators now have a platform overview, filtered account management, and activity history alongside lawyer verification. See [Phase 12 usage and safeguards](docs/phase-12.md).

Phase 13 unifies all role layouts, adds mobile navigation and case shortcuts, improves form accessibility, and serves Bootstrap locally. See [the UI polish guide](docs/phase-13.md).

Phase 14 bounds API JSON requests, improves safe error responses, tightens the browser policy, and validates the integrated application. See [the final verification report and remaining boundaries](docs/phase-14.md). **Verified: 137 automated tests, nine packaged-server HTTP checks, and all three dashboard roles on desktop/mobile.**

## Files and responsibilities

| File | Purpose |
| --- | --- |
| `backend/pom.xml` | Maven dependencies, Java version, executable JAR packaging, and copying the frontend into static resources. |
| `backend/src/main/java/com/securelawyercloud/SecureLawyerCloudApplication.java` | Starts Spring Boot, scans components, and starts embedded Tomcat. |
| `backend/src/main/java/com/securelawyercloud/controller/HealthController.java` | Exposes the health endpoint and chooses HTTP 200 or 503. |
| `backend/src/main/java/com/securelawyercloud/service/DatabaseHealthService.java` | Executes the database connectivity query through Spring JDBC and the configured datasource. |
| `backend/src/main/java/com/securelawyercloud/dto/HealthResponse.java` | Defines the JSON response fields. |
| `backend/src/main/resources/application.properties` | MySQL environment settings, Flyway migrations, Hibernate schema validation, server binding, connection timeouts, and safe public error settings. |
| `backend/src/test/java/com/securelawyercloud/controller/HealthControllerTest.java` | Three HTTP contract and failure tests; no real database needed for these tests. |
| `backend/.env.example.ps1` | Example local environment settings, with a placeholder password. |
| `backend/start.ps1` | Loads optional local settings and starts Maven using project-local tools when available. |
| `database/create-database.sql` | Creates the MySQL database; includes dedicated-account and migration permission instructions. |
| `frontend/index.html` | Responsive connectivity page and link to account access. |
| `frontend/css/styles.css` | Navy, white, and muted gold visual styling with mobile layouts. |
| `frontend/js/health.js` | Fetches the real API response, shows JSON safely as text, and handles errors, retries, and timeouts. |
| `frontend/pages/.gitkeep`, `frontend/components/.gitkeep`, `frontend/assets/.gitkeep` | Reserve frontend folders for later phases. |
| `.gitignore` | Excludes local credentials, build outputs, logs, and downloaded development tools. |
| `README.md` | Setup, architecture, testing, and next-phase guidance. |
| `backend/src/main/java/com/securelawyercloud/entity/` | Account entities, role/verification/consultation enums, generated identity, timestamps, and optimistic locking. |
| `backend/src/main/java/com/securelawyercloud/repository/` | Four `JpaRepository<Entity, String>` interfaces with email/profile lookup methods. |
| `backend/src/main/java/com/securelawyercloud/util/PrefixedId.java` | Annotation assigning the Hibernate ID generator to entity IDs. |
| `backend/src/main/java/com/securelawyercloud/util/PrefixedIdGenerator.java` | Allocates each prefixed ID using a MySQL row lock in the entity's transaction. |
| `backend/src/main/resources/db/migration/V1__account_entities.sql` | Creates account tables, constraints, indexes, and initial ID counters. |
| `backend/src/test/java/com/securelawyercloud/entity/AccountModelTest.java` | Tests validation, normalized email, profile roles, lawyer defaults, and hash serialization protection. |
| `backend/src/test/java/com/securelawyercloud/repository/AccountPersistenceTest.java` | Opt-in real MySQL persistence, constraint, transaction, and concurrency tests. |

The `.tools/` directory holds a project-local JDK, Maven, and dependency cache when prepared on this workstation. It is ignored by Git. On another machine, install Java 21 and Maven 3.6.3 or newer. Spring Boot version requirements: https://docs.spring.io/spring-boot/3.5/system-requirements.html.

## Create the MySQL database

Start MySQL 8.0 or newer, then open its CLI (enter your password at the prompt):

```powershell
mysql --user=root --password
```

Run:

```sql
CREATE DATABASE IF NOT EXISTS secure_lawyer_cloud
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE secure_lawyer_cloud;
SELECT DATABASE(), 1;
```

The same SQL is in `database/create-database.sql`. This operation preserves an existing database. For a dedicated application account, follow the commented commands in that file using your own password. Phase 2 startup runs Flyway and needs the listed schema privileges in addition to application read/write permissions. Flyway records applied migrations, so subsequent starts validate and reuse the existing schema. Do not manually run or edit an already applied migration.

## Configure and start the backend

In PowerShell, from the new project's root:

```powershell
$env:DB_USERNAME = Read-Host 'MySQL username'
$secret = Read-Host 'MySQL password' -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
# This workstation has a generated JWT key in the gitignored backend/.env.local.ps1.
# On a fresh machine, generate and keep a private key:
# $env:JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
.\backend\start.ps1
```

Alternatively, copy `backend/.env.example.ps1` to the gitignored `backend/.env.local.ps1`, replace the placeholders locally, and run `backend/start.ps1`. No real password is included in source code. The script loads that file only when it exists. Standard Spring Boot does not automatically load `.env` files.

With Java 21 and Maven installed globally you can also run, from `backend/`:

```powershell
mvn spring-boot:run
```

Set the database variables in the same terminal first. Stop with Ctrl+C. After stopping, you can clear session credentials with `Remove-Item Env:\DB_PASSWORD`.

### MySQL connection settings

| Variable | Default / requirement |
| --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/secure_lawyer_cloud?sslMode=PREFERRED&connectionTimeZone=UTC&connectTimeout=5000&socketTimeout=5000` |
| `DB_USERNAME` | Required; no built-in username. |
| `DB_PASSWORD` | Required; no built-in password. |
| `JWT_SECRET` | Required Base64-encoded random key, at least 32 decoded bytes; see Phase 3 guide. |
| `SERVER_ADDRESS` | `127.0.0.1` for local development. |
| `SERVER_PORT` | `8080`. |

Spring resolves these variables and configures Connector/J and the Hikari datasource. Flyway applies pending versioned migrations first; Hibernate then checks the entity mappings using `ddl-auto=validate`, without silently altering tables. A bad database configuration or schema mismatch prevents application startup; a connection lost after startup produces an HTTP 503 health response.

The default database SSL mode is for local development and can fall back to an unencrypted connection. Production TLS and certificate verification must be configured in a later phase; this foundation is not a deployed secure document system.

## Start the frontend

Once the backend is running, open **http://localhost:8080/**. No separate frontend server or Node build is required. Maven copies `frontend/` into the application's static resources. Restart `spring-boot:run` after changing frontend files so Maven copies the updates.

The page calls the relative URL `/api/health`, so the browser and API use the same origin. No permissive CORS rules are needed. Opening `index.html` directly with `file://` is unsupported and displays a helpful error. Bootstrap CSS is loaded from its public CDN with integrity verification and requires internet access.

## Test the API

Open http://localhost:8080/api/health or run:

```powershell
Invoke-RestMethod http://localhost:8080/api/health | ConvertTo-Json
```

Expected HTTP 200 response:

```json
{
  "status": "UP",
  "message": "Secure Lawyer Cloud Backend is running"
}
```

An unavailable database returns HTTP 503 with `status: DOWN` and a generic message. Health responses are not cached. No database credentials or SQL exception details are returned to the browser.

### Run automated tests and package

With globally installed tools, run `mvn clean package` in `backend/`. With the project-local tools, run from the project root:

```powershell
$env:JAVA_HOME = (Get-ChildItem .tools -Directory -Filter 'jdk-*' | Select-Object -First 1).FullName
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
& .\.tools\apache-maven-3.9.9\bin\mvn.cmd -f backend/pom.xml '-Dmaven.repo.local=.tools/m2' clean package
```

The executable artifact is `backend/target/secure-lawyer-cloud-0.0.1-SNAPSHOT.jar`. After setting the database environment variables, run it with Java 21:

```powershell
java -jar backend/target/secure-lawyer-cloud-0.0.1-SNAPSHOT.jar
```

## Phase 2 account model

| Entity / table | Generated first ID | Data and relationship |
| --- | --- | --- |
| `User` / `users` | `UI_001` | Common name, normalized unique email, phone, BCrypt hash, immutable role, active flag. |
| `Client` / `clients` | `CI_101` | One-to-one user link and optional address, city, state. |
| `Lawyer` / `lawyers` | `LI_01` | One-to-one user link, unique bar number, specialization, experience, education, languages, biography, location, consultation options, fee, availability, verification status. |
| `Admin` / `admins` | `AI_01` | One-to-one user link. No implicit access to legal documents. |

Each profile must reference a user of its matching role. Constructors enforce this, and SQL CHECK constraints plus composite foreign keys enforce it in MySQL too. Profile links are unique, required, lazy-loaded, and do not cascade-delete users. Profile-to-user references use `VARCHAR(12)` foreign keys; business entity IDs use `VARCHAR(12)` primary keys. User roles cannot be changed through entity setters. Phase 3 saves a new user and matching profile in one service transaction.

New lawyers start as `PENDING_VERIFICATION` and unavailable. Verification actions are not implemented yet. Ratings and case totals will be derived from future reviews and cases, rather than seeded as fabricated statistics. Languages/education are profile text fields in this phase; future filtering may normalize them into supporting tables.

All entities inherit creation/update timestamps and a version for optimistic locking. Validation covers required names and contact data, field lengths, experience bounds, nonnegative fees, and BCrypt hash format. Hashes are hidden from Jackson serialization. Phase 3 hashes passwords before persistence and adds a token-version counter for revocation. No default application accounts are seeded.

### How automatic IDs work

`id_sequences` is a supporting counter table keyed by the String prefix. Its numeric `next_value` is a counter, **not an entity ID**. Flyway's internal schema-history table also has its own tool-managed metadata key; all application entity IDs follow the required String format.

Saving an entity with a null ID invokes `@PrefixedId`. Within the existing transaction the generator locks its prefix row with `SELECT ... FOR UPDATE`, reads the next number, advances the counter, and returns the formatted String. Examples: `UI_001`, `UI_002`; `CI_101`, `CI_102`; `LI_01`, `LI_02`; `AI_01`, `AI_02`. Padding expands naturally (`UI_1000`) rather than truncating. There is no public ID setter and no `MAX(id)+1` race.

Counter allocation rolls back if its entity transaction fails. A committed ID is never reused even if that record is deleted. Locking works across application instances sharing MySQL. IDs remain predictable record identifiers, not authorization tokens; Phase 3 must enforce access controls independently. ID prefixes for cases, documents, and other future entities will be added in their respective phases.

### Run the real MySQL tests

The ordinary Maven build runs 37 unit/API/component tests and skips 88 opt-in MySQL tests. To run all 125, create an **isolated empty database** with a name such as `secure_lawyer_cloud_phase2_test_local1` (the historical test prefix is retained):

```sql
CREATE DATABASE secure_lawyer_cloud_phase2_test_local1
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

In a terminal with Java/Maven and the database credentials configured, set:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/secure_lawyer_cloud_phase2_test_local1?sslMode=PREFERRED&connectionTimeZone=UTC'
$env:RUN_MYSQL_TESTS = 'true'
$env:JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
# Run in backend/, or use the project-local Maven command above from the root:
mvn test
```

The integration test refuses a DB_URL without the `secure_lawyer_cloud_phase2_test_` prefix before Spring/Flyway starts. Most writes roll back; the concurrent test removes its own committed rows but intentionally preserves counter progress. Use a fresh empty test schema, not a schema containing your data. The test schema is retained for inspection. Restore or remove `DB_URL` and `RUN_MYSQL_TESTS` before starting the normal application; never point the application at the test database by mistake.

## Next: Phase 14, only after confirmation

Security testing, validation, error handling and final integration. Reviews remain blocked until the later workflow can verify actual case completion.

## Verification on this workstation

Phase 13 verified on 10 September 2026: all frontend syntax checks and packaging passed. Packaged-browser checks passed for all three roles on desktop/mobile, with no external asset requests, JavaScript errors, or horizontal overflow. Main health is UP. See [Phase 13 UI polish](docs/phase-13.md).

Phase 12 verified on 10 September 2026: 125 tests passed plus synthetic admin browser workflows and mobile checks. Main health is UP with V11. See [Phase 12](docs/phase-12.md).

Phase 11 verified on 10 September 2026: all 117 tests passed. Main health is UP with V10. See [Phase 11 notifications](docs/phase-11.md).

Phase 10 verified on 10 September 2026: 109 tests passed, plus the complete synthetic lawyer/client meeting workflow in the browser. Desktop/mobile checks passed without JavaScript errors. Main health is UP with V9. See [Phase 10](docs/phase-10.md).

Phase 9 verified on 10 September 2026: all 97 tests passed (37 unit/API/component and 60 MySQL integration), with no failures or skips. Live synthetic document indexing and Gemini Q&A returned exact source quotes. Main health is UP with Flyway V8. See [Phase 9](docs/phase-9.md).

Gemini integration verified on 10 September 2026: all 80 tests passed, and a live synthetic case generated all eight analysis sections using Gemini 3.6 Flash. Browser checks confirmed client/lawyer display and permissions. Main health is UP. See [Gemini setup and free-tier limits](docs/gemini-setup.md).


Phase 8 verified on 9 September 2026:

- All 76 tests passed. Provider contract tests use a local synthetic HTTP server; MySQL tests use an isolated schema.
- Browser checks covered both roles, insights rendering, consent, client read-only access, source coverage and a 390px mobile layout.
- Main health is UP with Flyway V7 applied. Live OpenAI generation still requires private API-key configuration; see [Phase 8 setup and limits](docs/phase-8.md).

Phase 7 verified on 9 September 2026:

- All 58 tests passed: 15 unit/API tests and 43 MySQL integration tests, including authorization, state transitions, history and concurrent decisions.
- Browser checks confirmed lawyer dashboard totals, case review, acceptance with a note, and the client's updated status/history using isolated synthetic data.
- The packaged main app is running on port 8080 with health UP and Flyway V6 applied. Main users, cases and documents remain empty.
- See [the Phase 7 guide](docs/phase-7.md). Next phase: AI-assisted case analysis, after confirmation.

Phase 6 verified on 9 September 2026:

- All **52 automated tests passed** with MySQL enabled; all 11 focused document tests passed again after final validation/parser-buffer changes.
- Browser upload saved two synthetic PNGs as `DI_001` and `DI_002` in the isolated database ending in `20260909d`. The document panel showed encryption status, and the download action displayed integrity verification without console errors. The browser automation did not emit a download-completion event; a separate real HTTP download matched the original SHA-256 exactly.
- Assigned-lawyer document access, unrelated-user/admin denial, modified ciphertext/metadata, invalid files, encryption-key failures and failed-batch rollback are covered by tests.
- Final JAR packaged successfully, Flyway V5 applied to the main database, and health is UP on port 8080. Main users and documents remain empty.
- Keep the new document encryption key in private configuration and back it up. See [Phase 6 configuration and recovery](docs/phase-6.md); changing or losing the key prevents reading existing documents.

Phase 5 verified on 9 September 2026:

- All **41 tests passed** with real MySQL enabled, zero failures/errors/skips, including four concurrent retries creating exactly one case.
- Browser submission generated `CA_001`, displayed the correct lawyer and SUBMITTED status, safely rendered HTML-like input as text, and listed the saved case in My Cases. This synthetic case exists only in the isolated browser fixture database ending in `20260909d`.
- Final JAR packaging succeeded, Flyway V4 applied to the main database, and health returns UP on port 8080. Main users and cases remain empty; no test accounts or cases were inserted there.
- Secure document upload is Phase 6. Lawyer acceptance/rejection is Phase 7; submitted cases cannot yet qualify for reviews.

Phase 4 verified on 9 September 2026:

- All **34 automated tests passed**, with real MySQL enabled and zero failures, errors, or skips.
- Browser checks passed for verified-lawyer discovery, profile details, two-lawyer comparison, session selection, administrator approval, and lawyer profile editing using synthetic accounts in the isolated test database.
- The final executable JAR packaged successfully. Flyway V3 applied to the application database; the health endpoint returns UP. Main application users and reviews remain empty.
- The isolated test server was stopped and the main application restarted on port 8080. Review submission remains blocked until actual completed-case eligibility can be established.

Phase 3 verified on 9 September 2026:

- All **25 automated tests passed**, including the real MySQL authentication suite, all nine role combinations, token failure cases, account deactivation, logout revocation, and the existing persistence/concurrency tests.
- The executable JAR packaged successfully. Flyway V2 applied to the application database, and the health endpoint remains UP.
- Browser sign-in displayed real client account IDs and logout returned to the sign-in form. Browser testing used only the isolated `secure_lawyer_cloud_phase2_test_20260909c` database.
- Browser lawyer registration and subsequent sign-in also passed, displaying generated `UI_014` / `LI_01` and pending verification. The temporary test server was stopped; its synthetic records remain only in the isolated test database.
- A random signing key is stored in the gitignored local environment file. Database credentials remain process environment variables.

Phase 2 verified on 9 September 2026:

- Maven `package`: BUILD SUCCESS; **14 tests passed, zero failures/errors/skips**, with real MySQL tests enabled.
- Flyway migration applied to a separate test schema, then validated successfully on a subsequent run.
- Persisted and loaded all four entity types, with String primary/foreign keys and the requested initial ID formats.
- Tested duplicate email/bar/profile constraints, mismatched profile roles, referenced-user deletion protection, plaintext-password rejection, timestamps/version updates, rollback, and 12 concurrent account/profile transactions.
- Flyway migration then applied to `secure_lawyer_cloud`; Hibernate schema validation passed.
- Application tables remain empty; initial counters are `UI_: 1`, `CI_: 101`, `LI_: 1`, `AI_: 1`. Test data was confined to `secure_lawyer_cloud_phase2_test_20260909a`.
- Packaged backend restarted successfully; health API and browser frontend both show the requested UP response.
- The test schema is retained for inspection, separate from the application database.

Original Phase 1 checks (9 September 2026):

- Maven `package`: BUILD SUCCESS; 3 tests passed, 0 failures or errors.
- JavaScript syntax check: passed (`node --check frontend/js/health.js`).
- Local MySQL 8.0.43: database creation and `SELECT DATABASE(), 1` succeeded.
- Executable JAR started with Java 21 and established a real Hikari/MySQL connection.
- HTTP `/api/health`: 200 with the exact requested UP response; `/`: 200.
- Browser: the frontend displayed the real UP JSON, and clicking Check connection refreshed it successfully.
- Desktop layout visually inspected. Mobile breakpoints are included in CSS but have not been separately browser-tested.

The supplied local database credentials were used only in process environment variables, not saved in project files.





### Phone and ID storage (migration V12)

Indian mobile numbers are stored as `BIGINT` with a database check for 10 digits starting with 6–9. Registration accepts the national number without `+91`. A JPA converter keeps contact values as strings in the API while storing Java `Long` values in MySQL.

Prefixed entity IDs and their reference columns are `VARCHAR(12)`. UUID submission/request keys remain `VARCHAR(36)`; encryption key identifiers remain `VARCHAR(32)`. The ID generator fails before exceeding 12 characters. Reducing a VARCHAR limit tightens validation; it does not save 20 bytes on every existing short ID.

V12 validates all existing values before altering application tables, converts valid existing Indian `+91` / `91` mobile values to their 10-digit national form, and preserves foreign keys. Stop the app and back up MySQL before applying it: MySQL DDL is not transactional. Invalid phone values or IDs longer than 12 characters stop the migration for correction.
