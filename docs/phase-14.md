# Phase 14 — final integration and security regression checks

This phase validates the local Java application and addresses request-size and error-response gaps. It does not deploy the application or constitute an independent penetration test.

## Changes

- API JSON bodies are limited to **64 KiB before deserialization**. Both declared lengths and unknown-length/chunked bodies are checked. Requests over the limit receive a sanitized `413` response. Existing multipart upload limits remain separate and unchanged.
- Missing public resources return `404`, malformed multipart requests return `400`, and oversized uploads retain `413`, rather than being reported as generic server failures.
- Database constraint conflicts use a record-level message; registration retains its specific duplicate-account handling. Error responses include `Cache-Control: no-store` and do not expose SQL, parser details, or stack traces.
- The browser Content Security Policy now permits styles only from the application origin, matching the locally packaged Bootstrap stylesheet.
- Added regression tests for request-size boundaries, UTF-8 preservation, unknown-length JSON, multipart independence, error status/privacy, and browser security headers.

No database migration, encryption-key change, external AI request, or application-data migration is part of this phase.

## Verification

Verified on 10 September 2026:

- **137 automated tests passed**, with zero failures, errors, or skips (12 new regression tests). The full MySQL-enabled suite completed successfully; packaging then succeeded using those tested classes.
- **Nine packaged-server HTTP checks passed**, including malformed JSON, missing pages, both declared and chunked oversized bodies, unauthenticated admin/document/private-file routes, and security headers.
- Client, lawyer, and admin dashboards passed desktop (1440 px) and mobile (390 px) browser checks. Coverage includes keyboard skip links, mobile navigation/Escape, password visibility/reset, case shortcuts, notifications, admin users, registration layout, and primary-button contrast. No horizontal overflow, JavaScript/console errors, or external browser requests were reported.
- All frontend JavaScript files passed syntax checks. The client desktop screenshot was also visually inspected.
- A pattern scan of 168 source/documentation files found no common OpenAI/Gemini key patterns. This is a limited hygiene check, not a comprehensive secret audit.
- The executable JAR was checked for private environment files, private-document paths, tool directories, and encrypted document entries; none were included. The new request filter and local Bootstrap asset are packaged.

Local test evidence is under `backend/target/`: `phase14-tests.log`, `phase14-package.log`, `phase14-http.cjs`, `phase14-ui.cjs`, and `phase14-*.png`. These build artifacts are gitignored.

The database-backed suite uses only `secure_lawyer_cloud_phase2_test_20260909i`; browser checks use only `secure_lawyer_cloud_phase2_test_20260909d`. Integration tests refuse a database URL outside the isolated test naming pattern. The synthetic browser accounts are not production accounts.

Coverage includes authentication and all role combinations; expired/revoked tokens and inactive accounts; profile verification; case ownership and decisions; encrypted upload/download, tampering and rollback; scoped AI analysis and document questions with mocked providers; meeting conflicts and transitions; private notifications; and admin account changes/audit history.

## Running the regression suite

From the project root, load the private environment file without displaying its contents. Set `RUN_MYSQL_TESTS=true`, `DB_USERNAME` and `DB_PASSWORD`, an isolated test `DB_URL`, and an absolute private test `DOCUMENT_STORAGE_PATH`. Use the bundled Java 21 runtime, then run:

```powershell
& .tools/apache-maven-3.9.9/bin/mvn.cmd -B -ntp -o -f backend/pom.xml '-Dmaven.repo.local=.tools/m2' test
```

Do not point this suite at the application database. Keep the document encryption key backed up; replacing it makes existing encrypted content unreadable. The private configuration must stay outside source control and shared artifacts.

## Remaining boundaries

- Case completion/closing and resulting review eligibility still need a real workflow; review submission remains blocked. This phase does not invent a case-completion action.
- AI provider availability and quota remain external dependencies. This phase uses mocked providers; earlier live synthetic Gemini checks are documented in the AI guides.
- This is a local deployment bound to loopback. Internet deployment, TLS/reverse-proxy configuration, independent security assessment, dependency vulnerability assessment, operational monitoring, and tested backup restoration are separate work.
- Authentication throttling is per process. Multi-instance deployments would require shared enforcement. JSON is bounded per request; infrastructure-level connection/concurrency limits are separate.
- Preserve a consistent backup of MySQL, private encrypted files, and the encryption key (stored separately with restricted access). A restore drill has not been performed in this phase.

The original plan ends at Phase 14. Additional features or public deployment should have an explicit next scope.

## Follow-up: automatic client lawyer list (11 September 2026)

The client dashboard now automatically requests up to four verified lawyer profiles, with View all opening the paginated directory. Cards show specialization, years of experience, location, biography, languages, consultation mode/fee, availability and ratings. Search by name/text plus specialization and minimum-experience filters are available directly on the dashboard. Select lawyer opens the existing case form with the chosen profile; full details and comparison remain available. Loading, empty, retry and refresh states are included.

Browser checks passed against the isolated synthetic database: automatic loading, profile details, search, selection, mobile overflow, empty list and failed-request recovery. JavaScript syntax and Maven packaging passed. No backend behavior or database records were changed. The application database had one pending, unavailable lawyer at diagnosis; an administrator must verify that profile and the lawyer must enable availability before clients can select it.
