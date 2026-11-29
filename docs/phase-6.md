# Phase 6 — Secure document upload and access

Clients can open a submitted case from My Cases, upload multiple evidence files, and download them after server-side authorization and integrity verification. Every document receives a backend-generated `DI_` ID. The assigned lawyer has authorized document list/download APIs; their case dashboard and review interface arrive in Phase 7. Administrators have no document-content access.

## Security and storage

- Actual file bytes are encrypted with AES-256-GCM, a 256-bit key, a fresh random 96-bit nonce per document and a 128-bit authentication tag.
- SHA-256 is calculated over the original bytes. Download verifies the GCM tag, authenticated metadata, expected length and checksum before returning any plaintext.
- Authenticated metadata binds the ciphertext to its document ID, case, uploader, original filename, type, size, checksum, storage name and key ID. Moving or changing metadata invalidates decryption.
- MySQL stores metadata. The private filesystem stores only ciphertext named with a generated UUID plus `.enc`. No user filename becomes a storage path, and no static resource route serves the private directory.
- The endpoint accepts only the case owner as uploader. List/download access is limited to that client and the assigned lawyer. Another client/lawyer gets 404; administrators get 403. JWT account status and revocation checks remain active.
- Upload batches validate all files before writing. Metadata changes are transactional; an ordinary rollback removes ciphertext created by the failed batch. A process crash or unknown transaction result can leave an encrypted orphan. Reconcile stored names with database metadata during maintenance; never delete files automatically during an uncertain database outcome.
- Downloads use attachment disposition, no-store caching and `nosniff`. The downloaded copy is intentionally decrypted. Original evidence bytes, including image metadata, are preserved.
- Multipart buffering, image validation and document parsing use memory, with no application-created plaintext temporary files. Transient plaintext exists in server memory during validation/encryption/decryption. This is not a claim about operating-system swap or crash dumps.

The server does not encrypt case narratives or metadata at the application layer. This phase encrypts uploaded document contents. Structural file validation is not antivirus scanning or a legal authenticity certification.

## Limits and validation

Supported files: PDF, DOCX, PNG and JPEG. Up to 5 files per request, 5 MB per file, 20 MB total and 50 files per case. Uploads to CLOSED or REJECTED cases are blocked. Same-case uploads are serialized and the quota uses a locking read. Duplicate filenames are safe and create distinct documents; upload retries are not idempotent, so reopen the list after a connection interruption before retrying.

Validation examines actual bytes rather than trusting the supplied MIME type. PDFBox parses PDFs and rejects encrypted, empty, excessive-page and selected active-content documents. DOCX validation bounds ZIP entries, decompressed bytes and compression ratios, disables XML external entities/DOCTYPEs, rejects macros/embedded objects/ActiveX paths, then parses the Word document with POI. Image decoding checks format, dimensions and pixel count. Filenames containing paths, control/format characters or forbidden separators are rejected.

Parsers: [Apache PDFBox 3.0.8](https://pdfbox.apache.org/download) and [Apache POI 5.5.1](https://poi.apache.org/download.cgi). POI temporary-file behavior is explicitly disabled using its [ZIP entry configuration](https://poi.apache.org/apidocs/dev/org/apache/poi/openxml4j/util/ZipInputStreamZipEntrySource.html) and [package-part configuration](https://poi.apache.org/apidocs/dev/org/apache/poi/openxml4j/opc/ZipPackage.html).

## Configuration and startup

Required environment variables, in addition to existing database/JWT settings:

| Variable | Purpose |
| --- | --- |
| `DOCUMENT_AES_KEY` | Exactly 32 cryptographically random bytes encoded as Base64 |
| `DOCUMENT_KEY_ID` | Identifier for the configured key; default `primary-v1` |
| `DOCUMENT_STORAGE_PATH` | Absolute private directory outside frontend and build resources |

This workstation has a newly generated independent document key in the gitignored `backend/.env.local.ps1`. The configured main storage directory is `.private-documents` under the project and is gitignored. No real document key or database password is included in source or browser JavaScript.

Start normally with `backend/start.ps1`; it loads the local environment file. Flyway applies V5 and Hibernate validates the document schema. Windows must permit the Java process to read/write and resolve the private directory.

**Back up the document key securely and retain its key ID.** Also back up MySQL metadata and ciphertext together. Losing the key makes documents unreadable. Do not generate a new key at every start or replace it after uploading documents. This version loads one key; key rotation requires an explicit migration/multiple-key design and is not implemented. Protect the key/configuration and private storage with appropriate filesystem permissions. Network deployment still requires HTTPS and deployment-specific hardening.

For a fresh installation only, generate a key locally without printing it:

```powershell
$documentKeyBytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($documentKeyBytes)
$env:DOCUMENT_AES_KEY = [Convert]::ToBase64String($documentKeyBytes)
$env:DOCUMENT_KEY_ID = 'primary-v1'
$env:DOCUMENT_STORAGE_PATH = 'C:\private-lawyer-documents'
```

Persist the key using private configuration/secret storage before restarting. The example directory must be writable by the service account and must not be a public web directory.

## API

| Method | Route | Permission |
| --- | --- | --- |
| POST | `/api/client/cases/{caseId}/documents` | Owning client; multipart repeated `files` fields; returns 201 |
| GET | `/api/cases/{caseId}/documents` | Owning client or assigned lawyer |
| GET | `/api/documents/{documentId}/download` | Owning client or assigned lawyer; verified binary attachment |

Metadata DTOs expose ID, case ID, filename, media type, size, encryption status and upload time. They omit physical storage names, checksums, nonces and key IDs. Missing, modified or unreadable ciphertext blocks the entire download with a sanitized error. Logs record document/case/actor IDs for upload, access, cleanup and integrity events, never file content or keys. Upload events are emitted after commit.

## Files

- `V5__secure_documents.sql`: metadata table, constraints, case/uploader foreign keys, index and `DI_` counter.
- `CaseDocument`, `CaseDocumentRepository`, `DocumentResponse`: persistence, queries and safe response fields.
- `DocumentValidator`: file and decompression/XML/image validation.
- `DocumentCipher`: AES-GCM, nonces, authenticated metadata and SHA-256.
- `EncryptedDocumentStore`: private ciphertext file operations, no overwrites or path traversal.
- `DocumentService`: case authorization, batch transaction, rollback cleanup and verified download.
- `DocumentController`: multipart/list/download REST endpoints.
- `frontend/js/documents.js`: case document panel, multiple-file upload, feedback and authenticated Blob downloads.
- `DocumentSecurityTest`, `DocumentIntegrationTest`: cryptography, validation, storage, authorization, batch failure and tampering tests.

## Verification

All 52 automated tests passed with MySQL enabled (15 unit/API tests and 37 integration tests). After the final filename and parser-buffer changes, all 11 focused document tests passed again. Tests use `secure_lawyer_cloud_phase2_test_20260909g` and temporary/test storage; they never seed the main database.

The browser check uses existing synthetic accounts/case `CA_001` in the separate database ending in `20260909d`, with ciphertext in `.private-documents/browser-test`. The original tiny test PNGs are developer fixtures in `backend/target/phase6-fixtures`, not application storage.

Browser multi-file upload created `DI_001` and `DI_002`; the document panel and download verification feedback rendered correctly with no browser error logs. The browser tool did not emit a download-completion event. A separate real HTTP download matched the original SHA-256 exactly, and the assigned lawyer's HTTP list returned both documents. The test server was stopped. The final main app is running on port 8080, health UP, with V5 applied and no test users/documents in the main database.

For integration tests, set a test `DOCUMENT_AES_KEY` (or load the local environment) and a separate `DOCUMENT_STORAGE_PATH`. The document integration test overrides storage with a temporary directory; other Spring test contexts still require valid document configuration at startup. Ordinary unit tests require no secrets or database.

Next, only after confirmation: Phase 7 lawyer dashboard, case review, accept/reject. No Request More Information feature is introduced.
