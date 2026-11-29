# Phase 9 — document questions with cited evidence

Assigned lawyers can open **My cases → Review case → Ask your documents**. Confirm the Gemini disclosure, select **Prepare documents**, and ask a question. The answer includes verified quotes and document/segment identifiers. Clients upload evidence through their existing case page; document questions are available only to the assigned lawyer.

## Retrieval and storage

1. The backend checks assignment, decrypts each authorized document in memory, and verifies its AES-GCM authentication and SHA-256 checksum.
2. PDFBox/POI extract text using the existing parser limits: 50 PDF pages and 20,000 characters per file. Images/scanned text without extraction are explicitly skipped; there is no OCR.
3. Text is split into 1,200-character segments with 150-character overlap. The index holds at most 40 segments, newest documents first. Coverage lists partial/skipped documents.
4. Gemini `gemini-embedding-001` generates 768-dimensional document embeddings in synchronous batches of at most eight. Vectors are validated and normalized.
5. Text, vectors, filenames, and coverage are stored together as an AES-256-GCM encrypted MySQL blob in Flyway V8's `case_document_indexes` table. Its primary key is the existing String case ID; authenticated metadata binds the case, document fingerprint, and embedding model. No separate vector service is required for this bounded project.
6. Each question gets a query embedding. The server decrypts only that case's index and ranks its segments with cosine similarity, selecting up to five. It verifies the selected original documents again before asking Gemini for an answer.
7. Strict response validation rejects unknown source IDs, missing citations, invented quotes, malformed output, and incomplete responses. Exact quotes must occur in the retrieved segment. This verifies citation identity and text, **not the correctness of every inference**. Human review remains necessary.

Segment numbers identify extracted text, not original page numbers. Answers cover retrieved excerpts, not every document. An insufficient-evidence response uses a fixed server message rather than presenting an uncited answer. Questions and answers are not persisted, logged, or placed in browser storage; the UI clears them on navigation. The index remains encrypted for reuse.

## API

All endpoints require an authenticated, assigned lawyer. Clients/admins receive 403; unrelated lawyers receive a scoped 404. Responses use `Cache-Control: no-store`.

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | `/api/cases/{id}/rag` | Read state, coverage, freshness, and configuration; no provider calls. |
| POST | `/api/cases/{id}/rag/index` | Explicitly prepare/rebuild, with UUID `requestKey` and `consent: true`. |
| POST | `/api/cases/{id}/rag/ask` | Ask with `question` (1–1,000 characters), UUID `requestKey`, and `consent: true`. |

Index states: `NOT_READY`, `RUNNING`, `READY`, `EMPTY`, `FAILED`, or `INTERRUPTED`. New evidence makes an index stale and blocks questions until rebuilt. Evidence changes during indexing or answering prevent the old result from being returned as current. Case review status is never changed by document Q&A.

Short MySQL transactions claim work under the case lock; network calls run outside transactions. Two operations may run per application instance, one active operation per case. Index leases expire after 180 seconds, question leases after 90 seconds. Index rebuilds have a 15-second cooldown. Repeating the current request key does not repeat the provider call. There are no automatic retries or provider fallbacks. A failed rebuild preserves encrypted prior data but questions remain blocked until a successful rebuild. Failed questions release their claim.

## Configuration and limits

Uses the existing private `AI_ENABLED`, `AI_PROVIDER='gemini'`, `GEMINI_API_KEY`, `GEMINI_MODEL`, and document encryption settings. Keep the existing document encryption key. No new credential is needed. Requests use the API key header over TLS, a fixed Google endpoint, bounded responses, and timeouts.

The selected Gemini tier may impose rate/quota limits; this application cannot inspect or guarantee account billing. Free-tier content may be used to improve Google products. Use synthetic evidence for this project, as disclosed before submission. No billing activation, paid fallback, web search, or tools are enabled by this feature.

Protocol references: [Gemini embedding API](https://ai.google.dev/api/embeddings), [embedding normalization](https://ai.google.dev/gemini-api/docs/embeddings), [provider pricing and data-use terms](https://ai.google.dev/gemini-api/docs/pricing).

The next planned phase is **Phase 10: meeting scheduling**, after the user's confirmation.

## Verification — 10 September 2026

The complete suite passed: 97 tests, zero failures/errors/skips. New tests cover assigned-lawyer access, consent, encrypted persistence, empty/stale evidence, duplicate indexing, tampered indexes, unknown citations, concurrency, evidence changes during generation, normalized retrieval, embedding API contracts, incomplete output, and quota errors. Live Gemini testing used only a fictional tenancy DOCX in the isolated test database: one indexed segment, two skipped image documents, and a supported answer quoting the deposit deadline and disputed amount. The accepted case status stayed unchanged. Main startup applied V8 and `/api/health` returned UP.

Desktop and 390px mobile browser checks passed with zero JavaScript errors: consent gating, live cited answer, no horizontal overflow, clearing the answer, and no document-Q&A panel in the client's case view. The isolated browser server was stopped after verification.
