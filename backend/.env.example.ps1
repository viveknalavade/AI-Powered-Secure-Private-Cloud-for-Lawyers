# Copy to .env.local.ps1 (gitignored), then replace the placeholders locally.
$env:DB_URL = 'jdbc:mysql://localhost:3306/secure_lawyer_cloud?sslMode=PREFERRED&connectionTimeZone=UTC&connectTimeout=5000&socketTimeout=5000'
$env:DB_USERNAME = 'secure_lawyer_app'
$env:DB_PASSWORD = 'REPLACE_WITH_YOUR_LOCAL_DATABASE_PASSWORD'
# Required: generate once locally using the README instructions. Never commit the real value.
$env:JWT_SECRET = 'REPLACE_WITH_YOUR_GENERATED_BASE64_SECRET'

# Phase 6: generate and retain a separate random 32-byte Base64 document key.
# Set DOCUMENT_AES_KEY, DOCUMENT_KEY_ID and an absolute DOCUMENT_STORAGE_PATH.
# See docs/phase-6.md. Never replace the key after uploading files.

# Phase 8: optional cloud analysis. Keep the actual key only in private local configuration.
$env:AI_ENABLED = 'false'
$env:OPENAI_API_KEY = ''
$env:AI_MODEL = 'gpt-4.1-mini'

# Optional free-tier development provider (account quotas apply).
$env:AI_PROVIDER = 'gemini'
$env:GEMINI_API_KEY = ''
$env:GEMINI_MODEL = 'gemini-3.6-flash'
