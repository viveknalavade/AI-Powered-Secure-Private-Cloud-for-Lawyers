# Phase 7 — Lawyer case dashboard and review

Lawyers now land on a dedicated case dashboard showing their assigned cases and real totals for pending, active, completed, rejected cases and distinct clients. The paginated case list supports status filters. Case detail includes the client contact information, narrative, category, incident date/location, timestamps, encrypted evidence downloads, and case history.

Opening a case is read-only. Start review explicitly changes SUBMITTED to UNDER_REVIEW. Accept/reject is available from SUBMITTED, UNDER_REVIEW or AI_ANALYZED; accepted/rejected cases cannot be reversed through this API. A verified professional profile is required to accept. A lawyer whose verification is pending can still inspect/reject their existing assigned cases.

Optional decision notes are clearly marked as visible to the client. Clients see the changed status in My Cases and the note in case history when they reopen the case. There is no automatic notification or live push update in this phase.

## Permissions and consistency

Only the assigned lawyer can read or act through lawyer case endpoints. Another lawyer gets 404; clients and administrators are denied these endpoints. Case history is accessible only to its client and assigned lawyer. Document access keeps Phase 6 authorization and integrity checks; the lawyer document panel does not offer uploads.

Every action requires the case's current version. A database row lock and version check serialize concurrent actions; an outdated or contradictory action returns 409. The state change and its immutable history entry commit in one transaction. The UI prevents double clicks and asks the user to reload after a conflict or uncertain response.

History has generated `CHI_` String IDs, case/actor foreign keys, status, note, and timestamps. V6 backfills submission events for existing cases using their original creation dates, and new submissions now record an event within the submission transaction. No historical decision events are invented. History notes stay in the database, not console logs.

## Endpoints

| Method | Route | Purpose |
| --- | --- | --- |
| GET | `/api/lawyer/case-stats` | Scoped dashboard totals |
| GET | `/api/lawyer/cases?status=SUBMITTED&page=0&size=10` | Assigned cases, optional status filter, newest first |
| GET | `/api/lawyer/cases/{id}` | Private case and client details plus current version |
| POST | `/api/lawyer/cases/{id}/actions` | `{ "action": "START_REVIEW" / "ACCEPT" / "REJECT", "version": 0, "note": "optional" }` |
| GET | `/api/cases/{id}/history` | Participant-only chronological history |

Pages are zero-based, size 1–30. Unknown actions/status filters, missing versions and notes over 2,000 characters return 400. Final-state or stale decisions return 409. There is no client status-edit endpoint, general status setter API, case reassignment API or Request More Information feature.

## Using the app

Start with the existing `backend/start.ps1` and configured database/JWT/document variables. Sign in as a verified lawyer who has received a client submission. Select Review case, inspect the documents, optionally Start review, and choose Accept or Reject. Enter any client-visible explanation before deciding. Sign in as that client and reopen My Cases to see the result.

The app continues to require the Phase 6 encryption key and private storage path. No new secret is needed for this phase. Flyway applies V6 automatically; do not manually edit an applied migration.

## Files

- `V6__case_review_history.sql`: decision note field, history table, initial events and history ID counter.
- `CaseHistory`, `CaseHistoryRepository`: immutable history persistence.
- `LawyerCaseService`: scoped statistics, lists/details, state transitions and history authorization.
- `LawyerCaseController`: role-protected endpoints and validation.
- `LegalCaseRepository`: assigned-case queries and locked action lookup.
- `CaseService`: now records submission history atomically.
- `frontend/js/lawyer-cases.js`: dashboard, review details/actions and shared history display.
- Lawyer navigation, client details and document panel integration use the existing authenticated API helper and escape server-supplied text.
- `LawyerCaseIntegrationTest`: ownership, statistics, read-only GET, transitions, client visibility, validation, verification and concurrent decisions.

## Phase boundaries

AI insights arrive in Phase 8; document Q&A in Phase 9; meeting scheduling in Phase 10. An accepted case shows the future meeting step, but no scheduling endpoint/button is enabled yet. No case can be closed through the new actions, so reviews remain blocked pending a real completed-case workflow. Counts use stored statuses and never invent meetings, successful outcomes or AI results.

## Verification

Verified on 9 September 2026: all 58 tests passed (15 unit/API tests and 43 real MySQL integration tests), with no failures or skipped tests. Coverage includes assigned-lawyer access, client-visible history, invalid/stale decisions, professional verification, and concurrent accept/reject requests where exactly one succeeds.

Browser checks against the isolated synthetic database confirmed the dashboard totals, assigned case detail, evidence list without a lawyer upload form, explicit Start review, acceptance with a note, and the updated client list and history. The dashboard changed from one pending case to one active case. Synthetic script-like case text displayed literally.

The packaged main app was restarted on port 8080. Its health endpoint returned UP, Flyway V6 was successful, and the main database still contained zero users, cases and documents. Browser test data remains confined to the separate test database and document directory.

Next, only after confirmation: Phase 8 AI-assisted case analysis.
