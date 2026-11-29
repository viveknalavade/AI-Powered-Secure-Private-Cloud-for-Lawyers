# Phase 12 — administrative workspace

Sign in with a provisioned administrator account. **Overview** shows registered users, client/lawyer counts, active accounts, cases, upcoming meetings, pending profile verifications, encrypted document count, a case-status breakdown, and recent registrations. These are live database aggregates, not sample dashboard values.

**User management** supports name/email/user-ID search, role filters, active/inactive filters, and pagination. Cards contain identity/contact details, profile ID, registration time, and account state. Password hashes, session versions, tokens, document contents, and case narratives are excluded.

To change account access, select **Activate account** or **Deactivate account**, enter an administrative reason, and confirm the named account. Deactivation blocks authentication and revokes existing sessions. Reactivation permits a fresh sign-in and does not restore any old JWT. Cases, documents, notifications, meetings, and professional verification are retained; existing assignments/meetings are not automatically cancelled or reassigned. Inactive lawyers disappear from public discovery through its existing active-account filter.

Administrators cannot deactivate themselves. Account changes serialize through a database control-row lock, recheck that the acting administrator is still active, use optimistic target versions, and keep at least one administrator active. This also prevents two administrators from simultaneously deactivating each other. Conflicting updates require refresh.

**Lawyer verification** retains the existing review queue, professional details, approval/rejection actions, and optimistic version checks. The admin API now records the acting administrator and target profile with the verification change.

**Activity** lists account-state and verification actions with actor/target identifiers, reason, and time. Activity records are saved in the same transaction as the change: a failure/rollback leaves no phantom event. This is an administrative activity log, not a viewer for sensitive case/document logs. Recent registrations are separately shown on Overview. No historical administrative actions are backfilled.

## Access and implementation

All new routes require the ADMIN role. Clients/lawyers cannot access them. Existing case/document/AI/meeting/notification participant restrictions remain in force; this dashboard grants no additional confidential-content access.

| Method | Route | Purpose |
| --- | --- | --- |
| GET | `/api/admin/overview` | Platform totals, complete case-status breakdown, five recent registrations. |
| GET | `/api/admin/users?q=&role=&active=&page=0` | Filtered account directory, ten accounts per page. Omit unused filters. |
| PUT | `/api/admin/users/{id}/status` | Body: `active`, expected `version`, and `reason` (1–300 characters). |
| GET | `/api/admin/activity?page=0` | Administrative events, fifteen per page. |
| GET | `/api/admin/lawyers` | Existing lawyer verification queue. |
| PUT | `/api/admin/lawyers/{id}/verification` | Existing status/version contract, now with actor audit. |

Queries use bound parameters and explicit safe fields. Responses use `Cache-Control: no-store`; frontend text is escaped. Account roles and passwords cannot be changed through these routes. No delete, impersonation, external messaging, or unrestricted evidence access is introduced.

Flyway V11 adds `admin_control` and `admin_activity`. Activity uses String IDs (`ADI_001` onward) and immutable actor/target identifier fields. Identifiers are retained independently of account deletion for audit continuity; this phase has no account deletion interface. Existing data and encryption keys are preserved. No new environment variable or dependency is needed.

Next: **Phase 13 — UI/UX polishing**, after user confirmation.

## Verification — 10 September 2026

All 125 tests passed (37 unit/API/component, 88 MySQL integration), with zero failures, errors, or skips. The new admin tests cover role isolation, confidential-document restrictions, exact aggregate counts, safe search output, deactivation/reactivation session revocation, stale updates, self-deactivation, concurrent administrators, verification auditing, and transaction rollback.

Browser checks used newly registered synthetic accounts in the isolated database: overview, user search, deactivate/reactivate, old-session rejection after both operations, fresh login, profile verification, and audit display all passed. Desktop and 390px mobile views had no horizontal overflow or JavaScript errors. The synthetic account was left active and its synthetic lawyer verified in the test schema only. Main health is UP with V11 applied.
