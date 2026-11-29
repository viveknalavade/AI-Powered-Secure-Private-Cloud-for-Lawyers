# Gemini free-tier setup

Gemini is now an alternative to OpenAI. Local settings select `AI_PROVIDER=gemini` and `GEMINI_MODEL=gemini-3.6-flash`. There is no automatic fallback to a paid OpenAI request.

1. Create your own key at https://aistudio.google.com/apikey.
2. In the existing gitignored `backend/.env.local.ps1`, add or update:

```powershell
$env:AI_ENABLED = 'true'
$env:AI_PROVIDER = 'gemini'
$env:GEMINI_API_KEY = 'YOUR_PRIVATE_KEY'
$env:GEMINI_MODEL = 'gemini-3.6-flash'
```

3. Save and restart the backend. Sign in as the assigned lawyer, open a synthetic case, and run analysis with the provider notice checked.

Do not paste the key in chat. Keep all existing database/JWT/document-key settings. `AI_MODEL` continues to configure OpenAI only; Gemini has its own model variable.

Free access is limited by your Google project, region/model availability and account quotas. Creating a key does not guarantee an available free quota. Keep your project on Google's free tier if you want no paid usage; the app cannot enforce or inspect Google billing settings. It does not activate billing, purchase credits or automatically retry paid requests.

Google's free tier may use content to improve its products. Use synthetic, non-confidential cases for this college-project setup. The UI displays that warning before generation. For confidential production work, review provider data terms or choose an appropriately configured local/private model instead.

The Gemini adapter uses the generateContent endpoint, a JSON schema with the existing eight outputs, header-only key authentication, TLS without redirects, a 45-second request timeout and the shared bounded response subscriber. Truncated, blocked, invalid and oversized responses fail without replacing the last successful encrypted result. Authorization, source coverage, state transitions and encryption are unchanged. Provider selection is explicit; switching providers does not delete existing saved results, and their stored model labels remain visible.

Sources: [Gemini pricing/free-tier data use](https://ai.google.dev/gemini-api/docs/pricing), [API keys](https://ai.google.dev/gemini-api/docs/api-key), [generateContent reference](https://ai.google.dev/api/generate-content).

Verified 10 September 2026: all 80 tests passed (29 unit/API/component tests and 51 MySQL integration tests). The supplied key could list models, but Gemini 2.5 Flash rejected new-account generation; the adapter default was updated to the provider-recommended Gemini 3.6 Flash. One live end-to-end synthetic case analysis then completed with all eight sections, two source-coverage entries and a current fingerprint. Browser checks confirmed both roles display the saved live result, the client has no run action, and the lawyer must check consent. No JavaScript errors occurred. Main app health is UP with Gemini selected. Test data remains isolated.

The key supplied in chat should be rotated privately before use beyond synthetic testing. Free-tier availability and billing status belong to the Google account; the app has not enabled billing or purchased credits.
