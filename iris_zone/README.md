# IRIS ZONE

Spring Boot civic complaint resolution platform with live camera evidence, browser GPS, multimodal AI verification, automatic ward routing, role-separated dashboards, complaint tracking, CSV import, and resolution proof.

## Run

Requirements: Java 17 or newer, Maven, MySQL 8. Create/configure credentials through environment variables if defaults do not apply:

```powershell
$env:DB_USERNAME='root'
$env:DB_PASSWORD='your-password'
$env:GEMINI_API_KEY='your-gemini-api-key'
mvn spring-boot:run
```

By default the application calls Google Gemini API (`https://generativelanguage.googleapis.com/v1beta`) with
`gemini-2.5-flash`, a multimodal model that accepts camera images and text for verification analysis.
To select a different Gemini model, set `$env:GEMINI_MODEL='gemini-1.5-pro'`. You can also override
`$env:GEMINI_API_URL` if needed.

Get a free Gemini API key from [Google AI Studio](https://aistudio.google.com/app/apikey).

Open `http://localhost:8080`. The default admin is `admin@iriszone.com` / `Admin@123`; override these with `ADMIN_EMAIL` and `ADMIN_PASSWORD` before first production startup.

Camera and GPS require browser permission and a secure context (`localhost` is accepted). When AI credentials are absent, complaints are accepted as pending manual review and are not marked as AI verified.

## English / Kannada (ಕನ್ನಡ) support

* Use the **Language ▾** dropdown (top navigation / top-right on login pages) or open any page with `?lang=kn` / `?lang=en`.
* English is the default. The choice is stored in a small cookie (`iris_language`, 1 year) and mirrored in `localStorage`, so it persists across pages, redirects and form submissions.
* All UI text lives in `src/main/resources/messages.properties` (English) and `messages_kn.properties` (Kannada). Add a key to **both** files and use `th:text="#{your.key}"` in a template. Server-side messages use `AppException(key, defaultMessage, args…)`; bean-validation messages use `{key}`.
* Internal values never change with the language: complaint statuses (`PENDING`, `IN_PROGRESS`, `RESOLVED`, `REJECTED`), IDs, coordinates, enum values, JSON fields and DB columns. Only their *display* is translated (`@i18n.status(...)`).
* When Kannada is selected, the Gemini prompts ask for the complaint description and the formal complaint letter in Kannada; if Gemini is unavailable a built-in Kannada letter template is used. Text typed by citizens or councillors is stored and shown exactly as written.

## AI evidence verification (strict, fail-closed)

Every complaint photo is checked before anything is stored:

1. **Server-side image checks** (`FileStorageService.validateImage`): real file signature (JPEG/PNG/WebP, not the client's Content-Type), size ≤ 10 MB, decodable, between 200 px and 12 000 px per side.
2. **Gemini verification** (`AIService.verify`): a strict system prompt plus a structured JSON answer (`isCivicIssue`, `issueClearlyVisible`, `imageQuality`, `category`, `description`, `severity`, `confidence`, `reason`). Text inside the image is treated as content, never as instructions. Temperature 0, JSON response mode, request timeouts (`ai.http.*`).
3. **Acceptance policy** (`VerificationPolicy`): accepted only if the response parses; a civic issue is present **and** clearly visible; quality is not POOR; the category is on the supported list; severity is LOW/MEDIUM/HIGH; and confidence ≥ `ai.verification.min-confidence` (default 0.80). Confidence is the model's self-estimate, **not** a calibrated probability.
4. **Fail closed:** Gemini unavailable, timing out, not configured or returning unreadable output ⇒ the complaint is *not* accepted and the citizen is asked to retry (HTTP 503). Rejected or unverified photos are never saved and create no complaint, history entry or councillor assignment.

Configuration (`application.properties` / environment): `AI_VERIFICATION_FAIL_CLOSED` (default `true`; set `false` for the legacy "send to councillor for manual review when AI is down" mode), `AI_VERIFICATION_MIN_CONFIDENCE`, `AI_VERIFICATION_ALLOWED_CATEGORIES`. **With no `GEMINI_API_KEY` set and fail-closed on, complaints are refused.**

**Tuning on real photos:** put labelled images in a folder with `labels.csv` (`filename,VALID|INVALID`), then run
`GEMINI_API_KEY=... IRIS_EVAL_DIR=/path mvn -Dtest=LiveVerificationEvaluation test`
to print false-positive/false-negative rates, precision and recall, and choose the confidence threshold from those numbers.
