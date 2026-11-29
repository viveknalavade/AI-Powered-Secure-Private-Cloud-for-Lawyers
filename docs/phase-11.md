# Phase 11 — in-app notifications

Clients and lawyers have a **Notifications** navigation item with an unread badge. Open the inbox to see newest updates, filter unread alerts, mark one alert read, or mark the currently displayed page read. Opening an alert marks it read and navigates to its case or case meetings. Meeting links include cancelled/past records rather than just upcoming meetings.

The badge checks every 30 seconds while the page is visible, and when the workspace is navigated or the page becomes visible. Polls never overlap and stop at sign-out. The inbox itself refreshes on request so newly arriving events do not move the list while someone is reading it. The badge shows `99+` above 99; the accessible label and inbox retain the full unread count. No browser notification permission is needed.

## Events and recipients

| Event | Recipient |
| --- | --- |
| New case submitted | Assigned lawyer |
| Case accepted or rejected | Case client |
| Meeting proposed, changed, or cancelled | Case client |
| Meeting confirmed | Assigned lawyer |
| Reschedule requested | Assigned lawyer |

Alerts use fixed short messages and case/meeting identifiers. They do not duplicate case descriptions, decision notes, meeting notes, addresses, video links, or evidence. The linked case/meeting remains the source of current details; an old notification records an event, not the current state.

This phase implements in-app notifications only. No emails, SMS, calendar invites, browser push, or external messages are sent. There are no meeting reminders or scheduled jobs. Events from before this feature was enabled are not backfilled.

## Transaction and access rules

Notification inserts join the case/meeting transaction with mandatory transaction propagation. A rolled-back action leaves no alert. Existing case/meeting request-key and version guards prevent retries from re-emitting events, and a unique recipient/event key provides a database safeguard. The action initiator does not receive their own event.

The authenticated user determines the inbox owner; callers cannot supply a recipient ID. Clients/lawyers can list/count/read only their own alerts. Other users' notification IDs return 404 on read. Admin and unauthenticated access are rejected. Opening a target also uses the existing participant authorization checks.

Read updates are idempotent and preserve their original microsecond timestamp. Page-read requests accept 1–10 explicit IDs, lock in sorted order, and roll back as a whole if any ID is not owned. New alerts arriving afterward remain unread. API responses use `Cache-Control: no-store`. Alerts and tokens are not stored in browser local/session storage.

## Schema and endpoints

Flyway V10 adds `notifications`, using String IDs (`NI_001` onward), recipient/case foreign keys, a unique recipient/event key, and inbox/unread indexes. Alerts are operational records; deleting their recipient or case cascades deletion of related notifications. This phase adds no deletion UI. Case history remains the separate audit record.

| Method | Route | Result |
| --- | --- | --- |
| GET | `/api/notifications?unread=false&page=0` | 10 newest items per page, total/pages/unread count. |
| GET | `/api/notifications/count` | Authenticated recipient's unread count. |
| POST | `/api/notifications/{id}/read` | Mark one owned alert read. |
| POST | `/api/notifications/read-page` | Body `{ "ids": ["NI_001"] }`; mark those owned alerts read atomically. |

No new environment settings, provider keys, or dependencies are required.

Next: **Phase 12 — admin dashboard, user management, and statistics**, after user confirmation.

## Verification — 10 September 2026

All 117 tests passed with no failures, errors, or skips (37 unit/API/component tests and 80 MySQL integration tests). New tests verify recipient isolation, protected endpoints, idempotent read timestamps, event recipients, retry deduplication, transaction rollback, atomic page-read behavior, unread pagination/counts, and case submission/decision notifications. Main startup applied V10 and health returned UP.

Browser checks passed for synthetic meeting alerts in both roles, links to case meetings, read-page and unread-filter controls, badge clearing, desktop and 390px mobile layouts, and polling stopping after sign-out. There were no JavaScript errors or mobile overflow. The isolated test server was stopped afterward; its synthetic meeting remains cancelled.
