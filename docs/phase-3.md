# Phase 3: Authentication and role-based access

Open http://localhost:8080/pages/auth.html to register or sign in. The health page remains at `/`.

## Implemented behavior

- Public signup accepts CLIENT or LAWYER, never ADMIN. User and profile are saved atomically with generated prefixed String IDs.
- Passwords require at least 12 Unicode characters and at most 72 UTF-8 bytes. BCrypt uses cost 12. Raw passwords are never persisted, returned, or deliberately logged. Sensitive request/response records redact `toString()`.
- Lawyers supply bar number, specialization, and experience, with optional additional profile fields. New profiles are pending verification and unavailable. Approval belongs to the later admin phase.
- Login returns an HS256 JWT expiring after 900 seconds. Decoding checks signature, algorithm, issuer, audience, timestamps, and user-ID shape. Protected requests also check the current account's active state, authoritative role, and token version in MySQL.
- Logout increments the token version, revoking **all existing sessions** for that account. A new login works. Requests already executing when logout completes cannot be retroactively undone.
- Roles are enforced in the security filter chain and on role endpoints. Admin tokens do not inherit client/lawyer endpoint access. `/api/auth/me` uses the validated token subject, never a caller-supplied user ID.
- The browser stores tokens only in memory. Reloading/closing the page clears local login state; no tokens in localStorage, sessionStorage, cookies or URLs. There are no refresh tokens or remember-me sessions.
- Separate Client, Lawyer, and Admin HTML templates show real account data. Full case dashboards are later work.

## Files and responsibilities

Paths below are relative to `backend/src/main/java/com/securelawyercloud/`:

| File / package | Purpose |
| --- | --- |
| `config/SecurityConfig.java` | JWT signing/verification, BCrypt, role rules, CSP, safe JSON security errors. |
| `security/TokenService.java` | Issues signed 15-minute tokens without personal contact details. |
| `security/AccountJwtConverter.java` | Checks current account state and builds role authorities. |
| `security/AuthRateLimitFilter.java` | Limits combined login/signup requests to 20 per minute per socket peer. |
| `service/AuthService.java` | Registration transaction, credential checks, account DTOs, logout revocation. |
| `controller/AuthController.java` | Register, login, current account, logout. |
| `controller/RoleWorkspaceController.java` | Three role-restricted account landing endpoints. |
| `dto/RegisterRequest.java`, `LoginRequest.java` | Validated inputs; public registration has a separate two-value role enum. |
| `dto/AccountResponse.java`, `LoginResponse.java` | Explicit response fields, no password hashes or entity serialization. |
| `exception/ApiException.java`, `ApiExceptionHandler.java` | JSON errors without stack traces, rejected values, or SQL details. |
| `service/AdminProvisioningService.java`, `config/AdminBootstrap.java` | Explicit local admin provisioning; never public admin registration. |

Other changes: `User.tokenVersion`, Flyway `V2__token_revocation.sql`, security dependencies and startup configuration, `frontend/pages/auth.html`, `client.html`/`lawyer.html`/`admin.html` templates, `frontend/js/auth.js`, and `frontend/css/auth.css`.

## Configure and start

Set DB_USERNAME and DB_PASSWORD as in the root README. On this workstation a random signing key was generated in **backend/.env.local.ps1**, excluded from Git and loaded by `backend/start.ps1`. No database password was saved in it. Do not share or commit that file.

On a fresh machine with PowerShell 7, generate a key without printing it:

```powershell
$env:JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
```

Keep the value in private configuration or a secret manager across restarts. Changing it invalidates existing tokens. Missing, invalid, or short keys prevent startup. The signing key is never sent to the frontend.

Start from the project root with `backend/start.ps1`. For direct `java -jar` or `mvn spring-boot:run`, load/set the database variables and JWT_SECRET yourself; only the PowerShell helper automatically reads the local file. Flyway adds the token-version column and preserves existing data.

## API contracts

| Method and route | Access / result |
| --- | --- |
| POST `/api/auth/register` | Public CLIENT/LAWYER; 201 account with generated IDs. |
| POST `/api/auth/login` | Public; 200 accessToken, tokenType, expiresIn, account. |
| GET `/api/auth/me` | Authenticated; own account. |
| POST `/api/auth/logout` | Authenticated; revokes existing account sessions. |
| GET `/api/client/dashboard` | CLIENT only. |
| GET `/api/lawyer/dashboard` | LAWYER only, including pending lawyers viewing their own status. |
| GET `/api/admin/dashboard` | ADMIN only. |
| GET `/api/health` | Public connectivity check. |

Registration fields: fullName, email, phone, password, role. For LAWYER include a `lawyer` object with barRegistrationNumber, specialization, yearsOfExperience. Optional lawyer fields: address, city, state, languages, education, professionalExperience, biography, consultationType (ONLINE/OFFLINE/BOTH), consultationFee. Images/uploads are not Phase 3.

Login takes email and password. Send `Authorization: Bearer <accessToken>` on protected calls. Validation errors return 400, duplicates 409, invalid/disabled credentials or missing/invalid tokens 401, wrong roles 403, and rate limiting 429. Errors contain `success: false` and a safe `message`. Authentication responses are not cached.

## Create an administrator explicitly

There is no default administrator or default password. Stop the server first. With normal database/JWT settings configured, set these local PowerShell variables:

```powershell
$env:ADMIN_BOOTSTRAP = 'true'
$env:ADMIN_BOOTSTRAP_NAME = Read-Host 'Administrator name'
$env:ADMIN_BOOTSTRAP_EMAIL = Read-Host 'Administrator email'
$env:ADMIN_BOOTSTRAP_PHONE = Read-Host 'Administrator phone'
$adminSecret = Read-Host 'New admin password (12+ characters)' -AsSecureString
$env:ADMIN_BOOTSTRAP_PASSWORD = [System.Net.NetworkCredential]::new('', $adminSecret).Password
.\backend\start.ps1
```

After setup succeeds, stop the server, clear ADMIN_BOOTSTRAP_PASSWORD, set ADMIN_BOOTSTRAP=false, and restart normally. Existing administrators are left unchanged; setup never resets their passwords or promotes an existing client/lawyer. Sign in on the normal page; the server selects the role.

## Security boundaries and limits

Authentication uses explicit Bearer headers, not automatically attached cookies or HTTP Basic. Sessions are stateless with CSRF disabled; add CSRF protection if cookie authentication is introduced later. Same-origin Fetch is used without permissive CORS. CSP restricts scripts/connections to this origin, blocks frames/objects, and allows the Bootstrap stylesheet CDN.

Static HTML templates contain no private account data and are public. Their data is loaded exclusively through authenticated, role-restricted APIs. Directly opening a template cannot expose another user's account.

The IP limiter is bounded and process-local. Behind a reverse proxy, all users may share its socket address; a production deployment needs trusted proxy configuration and a distributed limiter. This is not a complete internet-facing abuse-control system.

Local development uses HTTP on loopback. Configure HTTPS before external deployment. Email verification, password reset, MFA, refresh tokens, durable security audit storage, full admin management, case authorization, and encrypted document storage are not implemented yet. Future lawyer business operations must additionally require professional verification.

## Testing

All 25 tests passed with real MySQL enabled: 8 unit/API tests and 17 opt-in MySQL tests. Use the root README's isolated database naming convention, set JWT_SECRET, and set RUN_MYSQL_TESTS=true. Authentication tests cover BCrypt storage, generated IDs, pending lawyers, forbidden ADMIN signup, password bounds, all nine role combinations, generic login errors, expired/missing-expiry/wrong-issuer/wrong-role/tampered tokens, disabled accounts, duplicate emails, and logout revocation across sessions. Existing persistence and concurrency tests remain enabled.

Phase 4 starts only after confirmation: lawyer discovery, profiles, filtering, ratings and reviews.
