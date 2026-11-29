# Phase 10 — meeting scheduling

Both dashboards now have a **Meetings** page and an upcoming-meetings overview. Each case has its own meeting panel. Client case cards show the next meeting and response status.

## Using meetings

1. The lawyer accepts the case, opens it, and chooses **Schedule meeting**.
2. Enter the date/time, duration, online/offline type, video link or physical address, and optional notes. Dates are displayed in the browser's named time zone and sent/stored as UTC instants.
3. The client opens **Meetings** to **Accept meeting** or **Request reschedule**, with a note suggesting alternative dates/times.
4. The lawyer can change or cancel a future meeting from the case panel or Meetings page. Changed details reset the response to **PROPOSED** and require client confirmation again.
5. **Show all meetings** includes past and cancelled records. The default upcoming view excludes started/cancelled meetings.

Online meetings use a lawyer-provided HTTPS link; the app stores/displays the link and opens it separately. It does not create video rooms or integrate a video provider. Offline meetings show the physical address. Meeting updates are visible after refresh; notifications are reserved for Phase 11. No email, messages to external parties, calendar invitations, or automatic reminders are sent.

## Rules and concurrency

- Only the assigned lawyer can schedule, change, or cancel. Only the case client can accept/request rescheduling. Unrelated users cannot see a meeting or its case. Admins do not get meeting access through these APIs.
- Scheduling is available for `ACCEPTED`, `MEETING_SCHEDULED`, and `IN_PROGRESS` cases; rejected, pending, and closed cases cannot schedule.
- Start time must be at least one minute ahead and within the next year. Duration is 15–240 minutes. Online links must use HTTPS with a hostname and no embedded credentials; offline addresses are required.
- A lawyer or client cannot have overlapping non-cancelled meetings, including across different cases. Adjacent slots are allowed. A reschedule request keeps the old slot reserved until the lawyer changes/cancels it.
- Participant rows are locked in a consistent order before the case/meeting. `READ_COMMITTED` transactions ensure a simultaneous booking sees the previous transaction's committed reservation. No network calls occur while booking locks are held.
- A UUID creation key prevents duplicate creation. Reusing it returns the current meeting, including if it was subsequently changed/cancelled. Version checks reject stale changes/actions with 409 and a refresh instruction.
- Started and cancelled meetings are read-only. Cancellation preserves the record. If the last active meeting is cancelled, `MEETING_SCHEDULED` returns to `ACCEPTED`; `IN_PROGRESS` is not regressed. Merely reaching the meeting time never marks a case completed.
- Creation, changes, client responses, and cancellation append client-visible case history. Dates there are explicitly UTC. Decision notes remain intact.

Time-zone note: use the named zone displayed above the form. Invalid local times during a daylight-saving gap are rejected. An ambiguous repeated local time uses the browser's Date interpretation; verify the displayed time before proposing it.

## Persistence and API

Flyway V9 adds `meetings`, with generated String IDs (`MI_001` onward), a case foreign key, unique case/request key, time indexes, state constraints, and optimistic versioning. Existing tables/data and encryption keys are preserved.

| Method | Route | Access / purpose |
| --- | --- | --- |
| GET | `/api/meetings?upcoming=true&page=0&caseId=CA_001` | Client/lawyer; scoped list, 10 per page. `caseId` is optional. |
| POST | `/api/lawyer/cases/{id}/meetings` | Assigned lawyer creates using `requestKey` and `schedule`. |
| PUT | `/api/lawyer/meetings/{id}` | Assigned lawyer changes using `version` and `schedule`. |
| POST | `/api/lawyer/meetings/{id}/actions` | `CANCEL`, with `version` and optional `note`. |
| POST | `/api/client/meetings/{id}/actions` | `ACCEPT` or `REQUEST_RESCHEDULE`, with `version`; rescheduling requires `note`. |

`schedule` contains `startsAt` (ISO-8601 instant), `durationMinutes`, `type` (`ONLINE`/`OFFLINE`), `destination`, and optional `notes`. Meeting states are `PROPOSED`, `CONFIRMED`, `RESCHEDULE_REQUESTED`, and `CANCELLED`. API responses are not cached. User-supplied notes, addresses, names, and links are escaped in the UI.

## Verification

The full Java/MySQL suite passed 109 tests with zero failures, errors, or skips: 37 unit/API/component tests and 72 isolated MySQL integration tests. The 12 new meeting tests cover permissions, acceptance gates, idempotency, optimistic versions, client responses, cancellation history/state, invalid input/links, time overlap, simultaneous bookings, cross-case conflicts, and past-meeting behavior.

Next: **Phase 11 — notifications**, after user confirmation.

Browser verification on 10 September 2026 completed on the isolated synthetic case: online proposal, client acceptance, reschedule request, lawyer change to an offline location, renewed client acceptance, and cancellation visible to both roles. Desktop and 390px mobile layouts passed with no horizontal overflow or JavaScript errors. The test meeting remains as a cancelled audit record. Main health is UP with V9 applied.
