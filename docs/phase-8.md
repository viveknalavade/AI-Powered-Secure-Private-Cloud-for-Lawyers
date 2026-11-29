# Phase 8 — AI-assisted case analysis

The lawyer case page now includes AI case insights with exactly eight sections: case summary, important dates, people/parties, key facts, legal concerns, key issues, risk/priority and recommended next steps. The client can read the same saved result. AI suggestions are labeled for professional review and never accept/reject cases or predict court outcomes.

## Enable live generation

The adapter uses OpenAI Responses with a strict JSON schema and a configurable `gpt-4.1-mini` default. Set these values privately in `backend/.env.local.ps1`, then restart the app:

```powershell
$env:AI_ENABLED = 'true'
$env:OPENAI_API_KEY = 'YOUR_PRIVATE_API_KEY'
$env:AI_MODEL = 'gpt-4.1-mini'
```

Do not paste the key in chat or commit it. Keep the existing database, JWT and document encryption configuration. No new encryption key is needed. API access and usage charges belong to the configured provider account. Without configuration, existing account/case/document features continue to work, and the AI panel explains that generation is unavailable. There is no production mock or invented fallback analysis. Gemini is also supported for free-tier development; see [Gemini setup](gemini-setup.md).

The assigned lawyer opens a case, authorizes sending its description and extracted evidence text to OpenAI, and selects Run AI analysis. After completion, all eight sections and source coverage appear. Clients see the result after opening their case or refreshing analysis status. Re-run analysis deliberately starts a new paid request. No provider call is made simply by reading a page, submitting a case or uploading a document; explicit lawyer initiation avoids silently transferring confidential text before evidence is ready.

## Data handling and scope

Document authorization, AES-GCM authentication and SHA-256 integrity checks run before extraction. PDFBox reads at most 50 PDF pages / 20,000 text characters per file. DOCX text is limited to 20,000 characters; total document text sent is capped at 80,000 characters, plus the bounded case narrative. Images/scans without readable text, extraction failures and truncation are listed in source coverage. No OCR or image interpretation is claimed. A document integrity failure blocks the run rather than sending unverifiable content.

Decryption and text extraction use memory, without a plaintext file cache. Decrypted byte arrays are cleared after extraction; Java strings remain managed by garbage collection and cannot be guaranteed to be immediately erased. The structured output and source names/coverage are encrypted with the existing document AES key in MySQL. Random nonces and domain-specific authenticated data bind each result to its CSI_ ID and case. Losing that key also loses access to saved insights.

Only the case client and assigned lawyer can read insights; only the assigned lawyer can trigger a run. Administrators and unrelated users cannot read private analysis. Submitted contact details are not added to the prompt separately, but the narrative/evidence can contain personal information. The provider gets extracted text, not uploaded binary files, local storage paths, tokens or keys. No content or upstream errors are logged. No model tools, browsing or file-search access are enabled. Prompts instruct the model to treat documents as untrusted evidence, preserve uncertainty and attribute facts to source labels. Such references still require human verification; schema validation does not guarantee factual accuracy.

Requests use HTTPS, reject redirects and set `store: false`. This disables Responses application-state storage; it is not a guarantee of zero provider retention. Provider abuse-monitoring and account data controls still apply. See [OpenAI data controls](https://developers.openai.com/api/docs/guides/your-data), [structured output documentation](https://developers.openai.com/api/docs/guides/structured-outputs), and [the configured model's capabilities](https://developers.openai.com/api/docs/models/gpt-4.1-mini).

## Consistency and failure behavior

V7 creates `case_summaries`, a unique row per case with a generated CSI_ String ID. It holds the latest successful encrypted result and current attempt state. A locked case claim prevents overlapping runs; repeated use of the current request UUID returns its existing state. This is not a permanent ledger of every historical UUID. A 30-second per-case cooldown and two concurrent runs per application instance bound routine usage. Production operators must also configure provider project budgets; these controls are not a global billing quota.

Provider calls occur outside database transactions. Connect/request timeouts and a 150 KB response limit constrain upstream failures; no automatic paid retries are made. RUNNING attempts become retryable after a 120-second lease. A newer claim supersedes older work; old completions cannot overwrite it. Failed re-runs preserve the last successful result. There is no automatic background restart recovery worker.

A successful run changes SUBMITTED or UNDER_REVIEW to AI_ANALYZED and records case history only when the source fingerprint still matches. Accepted, rejected and later workflow decisions are never reversed by late AI output. New runs are disallowed on rejected/closed cases; saved insights remain readable. Added evidence makes the saved result visibly stale. Source changes during an in-flight run also leave that result stale and prevent an AI_ANALYZED transition. Successful re-runs replace the prior result; full analysis version history is future scope.

## Files and endpoints

- `ai/AnalysisProvider`, `OpenAiAnalysisProvider`: cloud adapter, strict output request, sanitized errors and bounded HTTP body handling.
- `ai/AnalysisOutput`: closed eight-section contract and server validation.
- `ai/CaseTextExtractor`: memory-only PDF/DOCX text extraction with explicit limitations.
- `ai/CaseAnalysisService`: authorization, claims, source fingerprint, encryption and status/history integration.
- `entity/CaseSummary`, `CaseSummaryRepository`, `V7__case_analysis.sql`: persisted latest result and run state.
- `CaseAnalysisController`: `GET /api/cases/{id}/ai` and `POST /api/cases/{id}/ai/analyze` with `{ "requestKey": "UUID", "consent": true }`.
- `frontend/js/analysis.js`: shared read-only client and actionable lawyer panel, escaped output, consent, source coverage and retry/status UX.

RAG questions and embeddings belong to Phase 9 and are not part of this phase. Start Phase 9 only after confirmation.

## Verification (9 September 2026)

All 76 tests passed with no failures/errors/skips: 25 unit/API/component tests and 51 real MySQL integration tests. New checks cover PDF/DOCX extraction, byte clearing and text limits; malformed/trailing/oversized AI output; HTTP schema/store:false contract and provider refusal/quota/error sanitization; participant permissions; encrypted persistence and tamper detection; failed re-runs; stale evidence; idempotent current-request retries; and concurrent requests with an intervening lawyer acceptance.

Browser checks against the isolated synthetic database confirmed real unconfigured-provider states for client and lawyer. Test-only intercepted responses exercised all eight insight sections, consent gating, a single run request and refresh, stale-result messaging, source coverage, client read-only access and script-like output displayed as text. Desktop and 390px mobile screenshots were inspected; there was no horizontal overflow or JavaScript error. No synthetic AI output was saved to the application database, and no real case content was sent to a provider during testing.

The packaged main app runs on port 8080, health is UP, and Flyway V7 applied successfully. Live OpenAI generation has not been tested because no API key is configured. This is a remaining deployment/configuration step, not a successful live-AI claim.

Live configuration check: the backend was restarted with AI enabled and the privately configured key. A real OpenAI request using the isolated synthetic CA_001 returned HTTP 429 (provider quota/rate capacity). No successful live analysis was produced. Main application health remained UP. Provider billing/quota or rate limits must be resolved before generation can be verified.

Live retest (10 September 2026): the isolated synthetic-case request again returned HTTP 429 (provider quota/rate limit). No successful live analysis was produced. The temporary test server was stopped.
