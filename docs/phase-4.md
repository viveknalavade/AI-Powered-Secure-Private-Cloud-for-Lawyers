# Phase 4: Lawyer discovery and professional profiles

Sign in at http://localhost:8080/pages/auth.html. Clients open **Find lawyers**; lawyers open **Professional profile**; administrators open **Lawyer verification**.

## Implemented

- Professional cards and detailed profiles with names, initials or photos, verification badges, specialization, experience, location/address, biography, education, professional experience, languages, availability, consultation modes, and fee.
- Search across name, specialization, and biography. Filters combine specialization, city/state, minimum experience, minimum rating, availability, and consultation mode. ONLINE/OFFLINE filters include lawyers offering BOTH.
- Sorting by most relevant (availability, rating, experience), highest rated, or most experienced, with a stable ID tie-breaker. Database-backed pagination is bounded to 30 rows per page.
- Only VERIFIED profiles whose user account is active can be discovered or opened by ID. Pending, rejected, and disabled profiles return 404 on directory detail and public photo routes.
- Compare up to three profiles; current profiles are fetched again when comparing. A currently available lawyer can be selected within the browser session. This does not create or send a case.
- Lawyers edit only their own profile. No target user ID comes from the form. Version checks reject stale saves with 409. Changes to specialization, years of experience, education or professional experience return the profile to PENDING_VERIFICATION; editing a rejected profile also requeues it. Contact/presentation/availability edits alone preserve existing approval.
- Bar registration number remains immutable through the profile editor. Lawyer users cannot alter verification status.
- Admins have a paginated pending/verified/rejected queue and can approve or reject profiles. This is the small prerequisite for discovery, not the full Phase 12 user-management dashboard. Approval is a platform review, not legal certification of a licence.
- PNG/JPEG photo upload, up to 2 MB, dimensions up to 4096 on each side and 8 megapixels total. The backend checks actual image bytes, validates dimensions before decoding pixels, resizes to at most 512 pixels, and re-encodes PNG to discard metadata. Original filenames never become storage paths. Photos are stored as MySQL BLOBs. A verified active lawyer's professional photo is public; pending/rejected/disabled photos are not. These are professional profile pictures, not confidential legal documents.
- Review schema, generated `RI_001` IDs, 1–5 validation, one review per case, paginated review reading, and real AVG/COUNT rating aggregation. Unrated profiles display “No reviews yet”. Client IDs, names, and case IDs are not exposed in review responses.

## Case-dependent features deliberately blocked

The original requirements allow reviews **only after the client's case is completed**. No cases/completion workflow exists yet. `CompletedCaseEligibility` defines that boundary; the production `PendingCaseEligibility` implementation always returns false. Posting a review therefore returns 403 until a real completed-case adapter replaces it. No bypass or fake case endpoint is exposed.

When case management is implemented, add a foreign key from `lawyer_reviews.case_id` to the cases table and implement eligibility using the actual client, assigned lawyer, and CLOSED case status. The uniqueness constraint already prevents multiple reviews for the same case. Tests inject a test-only eligible-case adapter to verify creation, duplicate rejection, privacy, and rating aggregation. This does not enable production review creation.

Case totals, successful-case counts, and “most cases handled” sorting also require the case model. The UI labels them unavailable rather than inventing numbers. Review submission controls will be enabled with completed-case eligibility. Selecting a lawyer is session-only; Phase 5 must connect it to real case submission and revalidate the lawyer on the backend.

## API routes

| Method / path | Authorization |
| --- | --- |
| GET `/api/lawyers` | Authenticated; discoverable lawyers only. |
| GET `/api/lawyers/{id}` | Authenticated; discoverable profile only. |
| GET `/api/lawyers/{id}/reviews` | Authenticated; discoverable lawyer; paginated, privacy-preserving review fields. |
| POST `/api/lawyers/{id}/reviews` | CLIENT and verified completed-case eligibility; currently fails closed. |
| GET `/api/lawyers/{id}/photo` | Public only when the lawyer is verified and active. |
| GET/PUT `/api/lawyer/profile` | LAWYER; own profile. PUT includes current `version`. |
| GET/POST `/api/lawyer/profile/photo` | LAWYER; own photo. POST multipart fields `file` and `version`. |
| GET `/api/admin/lawyers` | ADMIN; `status`, `page`, `size`. |
| PUT `/api/admin/lawyers/{id}/verification` | ADMIN; body `{ "status": "VERIFIED" or "REJECTED", "version": currentVersion }`. |

Directory query parameters: `q`, `specialization`, `location`, `minExperience`, `minRating`, `available`, `consultationType`, `sort`, `page`, `size`. Sort values: MOST_RELEVANT, HIGHEST_RATED, MOST_EXPERIENCED. Search wildcards are escaped; all filter values use prepared SQL parameters, and sorting comes from a fixed whitelist. Page responses contain items, page, size, total, totalPages.

Profile update fields: version, specialization, yearsOfExperience, address, city, state, languages, education, professionalExperience, biography, consultationType, consultationFee, available. Name/email/account credentials are not changed by this endpoint.

## Files

- `V3__lawyer_discovery_and_reviews.sql`: photo BLOB, review table and constraints, review ID counter.
- `LawyerDirectoryRepository`: parameterized searches, filters, ordering, paginated directory/queue/reviews, rating aggregation. Listing does not load image bytes or perform one query per card.
- `LawyerProfileService`: ownership, version checks, verification updates, photo persistence, completed-case review guard.
- `ProfilePhotoService`: file validation and PNG normalization.
- `LawyerDirectoryController` and `LawyerProfileController`: scoped endpoints and validated parameters.
- `LawyerReview`, `LawyerReviewRepository`, `ReviewRequest`, `ReviewResponse`: review persistence and transfer objects.
- `CompletedCaseEligibility` and `PendingCaseEligibility`: fail-closed dependency on future case completion.
- `LawyerProfileResponse`, `LawyerProfileUpdate`, `PageResponse`: explicit DTOs without credential fields.
- `frontend/js/discovery.js`, `frontend/css/discovery.css`, and role HTML templates: discovery, profiles, filters, comparison, editing, uploads, and admin verification. Server text is escaped before insertion. Selection exists only in the current page session.

## Running and verification

Use the existing `backend/start.ps1` with DB_USERNAME, DB_PASSWORD, and the private JWT key. Flyway applies V3 automatically. Use the Phase 3 guide to provision your real administrator explicitly; no default main-database accounts or demo lawyer profiles are inserted.

For a real directory entry: register a lawyer, edit the professional profile and availability, sign in as administrator to approve it, then sign in as a client. A new empty installation correctly has an empty directory.

All **34 automated tests passed** with real MySQL enabled (10 unit/API tests and 24 opt-in integration tests). They cover migration validation, visibility, privacy, combined filtering, ordering/pagination, escaped search wildcards, invalid query limits/sorts, ownership, stale saves, verification authorization, re-verification, photo validation/access, denied ineligible reviews, and aggregation/duplicates through a test-only completed-case adapter, alongside all earlier authentication/persistence tests.

Use the same isolated database prefix and RUN_MYSQL_TESTS setup documented in the root README. Browser fixtures are kept in `secure_lawyer_cloud_phase2_test_20260909d`, separate from application data. No reviews are seeded in the main database.

Browser verification passed for directory visibility, profile details, two-lawyer comparison, session selection feedback, approving a pending synthetic lawyer, and saving a lawyer's city. The test server was stopped afterward. The final JAR is running on port 8080 with Flyway V3 applied and health UP; main application users and reviews remain empty.

Phase 5 next, only after confirmation: client case submission to a selected lawyer. The review adapter must remain closed until the later workflow can actually establish case completion.
