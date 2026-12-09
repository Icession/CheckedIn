# CheckedIn

A seat-map attendance system for CIT-U classes.
Professors draw their room or laboratory, seat their students, and check
attendance by tapping seats (green = present, yellow = late, red = absent,
blue = excused). Students see their own attendance and absence hours.

IT342 – Systems Integration and Architecture 1 · G01 · Kurt Carcueva

| | |
|---|---|
| Requirements | [`docs/CheckedIn_SRS.pdf`](docs/CheckedIn_SRS.pdf) |
| Build progress | [`docs/BUILD_PLAN.md`](docs/BUILD_PLAN.md) |
| Where the code is | [`docs/CODE_GUIDE.md`](docs/CODE_GUIDE.md) |
| Diagrams | [`docs/diagrams/`](docs/diagrams/) |

## Project Increment 1 – User Accounts and Authentication

Built in Phase 1 (see [`docs/BUILD_PLAN.md`](docs/BUILD_PLAN.md)). Backend paths are under
`backend/src/main/java/edu/cit/checkedin/`, frontend paths under `frontend/src/`.

| Requirement | What we built | Where the code is |
|---|---|---|
| Account creation | The first sign-in needs a verified `@cit.edu` email (email code or GitHub). Then the user fills in the name form: first and last name are required and checked. The account row is created only after the name is saved (FR-003). The email is unique, so there are no duplicate accounts, and signing in with GitHub links the GitHub ID to the same account. Accounts are stored in the Supabase `users` table. | `auth/AuthService.java` (`saveName`), `auth/User.java`, `auth/UserRepository.java`, `auth/dto/SaveNameRequest.java`, `components/NameForm.jsx` |
| Credentials | CheckedIn has no passwords, by design (SRS v1.3, FR-001, FR-002, NFR-008): sign-in is a one-time 6-digit email code or GitHub. Codes are hashed with BCrypt and never stored in plain text. They expire after 10 minutes, allow 5 wrong tries, work only once, and an email can ask for at most 3 codes every 15 minutes. GitHub's client secret and all keys and passwords live only in `backend/.env`, which git ignores; the GitHub code-for-token exchange happens only on the server. | `auth/LoginCodeService.java`, `auth/LoginCode.java`, `common/PasswordEncoderConfig.java`, `auth/GitHubUserService.java`, `backend/src/main/resources/application.properties` (`checkedin.login-code.*`), `backend/.env.example` |
| Roles | Professors are the emails listed in `PROFESSOR_EMAILS` in `backend/.env` (FR-004); everyone else is a student. The role is checked again on every request (FR-008). | `auth/RoleService.java`, `common/SecurityConfig.java` |
| Login and logout | Plain error messages for a wrong, expired or already used code, too many wrong tries, a non-`@cit.edu` email, and a GitHub account without a verified `@cit.edu` email. A signed-in user gets an HttpOnly session cookie that lasts 8 hours (NFR-009). Sign out ends the session and deletes the cookie. | `auth/AuthController.java`, `auth/SessionService.java`, `auth/EmailAddressChecker.java`, `auth/GitHubLoginHandler.java`, `pages/SignInPage.jsx`, `components/SignOutButton.jsx` |
| Role dashboards | `/professor` and `/student`. After sign-in, each user is sent to their own dashboard. The backend answers 403 when one role calls the other role's API (`SecurityConfig`), and the pages send signed-out or wrong-role users back to the sign-in page. | `common/SecurityConfig.java`, `student/StudentDashboardController.java`, `App.jsx`, `pages/ProfessorDashboardPage.jsx`, `pages/StudentDashboardPage.jsx` |
| Navigation menu and frontend access control | Every signed-in page has a menu with only the pages of the user's role (professor: Dashboard, New section; student: Dashboard), the user's name with a Professor or Student badge, and Sign out; the current page is highlighted. A frontend route guard (`RequireRole`) sends signed-out users (or users who have not finished signing in) to the sign-in page and the other role to their own dashboard, showing "Loading…" while it checks (FR-008). The backend's 401/403 rules stay the real protection. | `components/PageHeader.jsx`, `components/RequireRole.jsx` (used in `App.jsx`), `utils/roles.js`, `hooks/useCurrentUser.js` |

**To run it:** copy `backend/.env.example` to `backend/.env` and fill it in (see "Set up the database",
"Set up Brevo for emails" and "Set up GitHub sign-in" below). Then start the backend with `.\mvnw.cmd spring-boot:run`
in the `backend` folder, and the frontend with `npm install` (first time only) and `npm run dev` in the `frontend`
folder. Open http://localhost:5173. The full steps are in "Run the project (Windows)".

## Project Increment 2 – User Profile and Password Management

Built on branches `feature/*` → `develop` → `main` (see "How we use Git branches" below). CheckedIn was
passwordless; Increment 2 **adds** password sign-in as a third way to sign in. Email code and GitHub sign-in
keep working as before. Progress: [`docs/BUILD_PLAN.md`](docs/BUILD_PLAN.md) ("Increment 2").

| Requirement | What we built | Where the code is |
|---|---|---|
| View profile | `/profile` for professors and students, linked in the menu ("Profile"). Shows the email, role, student ID (students) and the day the account was created. Email, role and student ID are read-only: the email is the sign-in identity, the role comes from `PROFESSOR_EMAILS`, and the student ID links to class records. | `profile/ProfileController.java` (`GET /api/profile`), `profile/ProfileService.java`, `pages/ProfilePage.jsx`, `components/ProfileDetails.jsx` |
| Edit profile | First and last name can be changed: required, trimmed, 1–50 letters, spaces, hyphens, apostrophes and periods ("Ma. Cristina", "Dela Cruz"). Checked on the page and again on the server (400 with a plain message). `GET`/`PUT /api/profile` always use the signed-in user from the session, never a user ID in the URL or body, so nobody can edit someone else's profile. | `profile/dto/UpdateProfileRequest.java`, `auth/NameRules.java`, `components/ProfileNameForm.jsx`, `utils/nameRules.js` |
| Password sign-in | A third way to sign in, next to the email code and GitHub (which keep working): "Sign in with password instead" on the sign-in page. A wrong email, a wrong password and an account without a password all get the same "Email or password is incorrect.", so nobody can find out which emails have accounts. After 5 wrong passwords for one email, password sign-in for that email is blocked for 15 minutes (`password_lockouts`; numbers in `application.properties`). A right password starts the same HttpOnly 8-hour session. | `password/PasswordController.java` (`POST /api/auth/password/sign-in`), `password/PasswordSignInService.java`, `password/PasswordLockout.java`, `components/PasswordSignInForm.jsx` |
| Secure password storage | Passwords are stored only as BCrypt hashes in `users.password_hash` (the existing `PasswordEncoder`); a database rule (`users_password_hash_is_bcrypt`) refuses anything else, and no API response contains the hash. Rules on the page and on the server: 8–64 characters, at least one letter and one number, not the email, and "Confirm password" must match. New accounts (email code or GitHub) create their first password on the name form. | `auth/User.java`, `password/PasswordRules.java`, `auth/AuthService.java` (`saveName`), `components/NameForm.jsx`, `utils/passwordRules.js` |
| Forgot / reset password | "Forgot password?" on the sign-in page opens `/forgot-password`. The answer is always "If that email has an account, we sent a reset link", so it never shows which emails have accounts. Brevo emails a link to `/reset-password?token=…`: the token is 256 random bits, only its SHA-256 hash is stored (`password_reset_tokens`), it works once and for 30 minutes, and one email can ask for at most 3 links per 15 minutes. Saving a new password uses up every open link of that user; a used, expired or unknown link gets a clear message. This is also how an account from before Increment 2 sets its first password. | `password/PasswordResetService.java`, `password/PasswordResetToken.java`, `integration/EmailTemplate.java`, `pages/ForgotPasswordPage.jsx`, `pages/ResetPasswordPage.jsx` |
| Change password | On the profile page: current password (checked with BCrypt), new password and confirm (same rules, and it must differ from the current one). Afterwards the old password no longer works and open reset links are used up; the user stays signed in. Accounts without a password see "Set a password" with a link to "Forgot password?". | `password/PasswordChangeService.java` (`PUT /api/profile/password`), `components/ChangePasswordForm.jsx`, `pages/ProfilePage.jsx` |

## Project Increment 3 – Core System Features

Built step by step on `feature/*` branches into `develop` (see "How we use Git branches" below): room layout →
class list → seats → attendance → absence hours → student page. Progress: [`docs/BUILD_PLAN.md`](docs/BUILD_PLAN.md).

| Requirement | What we built | Where the code is |
|---|---|---|
| Room layouts (FR-015, FR-017 – FR-023) | Layout builder (seats, workstations, tables, aisles, numbering, teacher's view), shared layouts by room name, a layout for every in-person and hybrid session (also a database rule). Unsaved work survives a refresh. | `layout/`, `components/Layout*.jsx`, `hooks/useDraftBackup.js` |
| Class list (FR-006, FR-007, FR-024 – FR-028) | Upload an .xlsx (up to 5 MB) with Student ID, Last Name, First Name; a preview marks missing fields, a bad ID format, duplicates in the file and IDs already in the section; saving keeps only valid rows and reports added and skipped. Add, edit or remove one student; blank template. Entries are linked to the student account with the same ID (whichever comes first), and a different last name is flagged. | `enrollment/`, `components/ClassListCard.jsx`, `ClassListImport.jsx`, `ClassListTable.jsx` |
| Seat plans (FR-022, FR-030 – FR-034) | Every in-person or hybrid session has its own seat plan ("Seat plan" on the section page). Auto-arrange by last name, then first name, from a corner of the room as shown on screen, row by row or column by column, skipping tables, aisles and no-chair spots; students who don't fit stay in Unassigned with a warning and a count. Each seat shows its number, student ID and last name; move a student to an empty seat or swap two. One student per seat and one seat per student (database rules). A layout change that removes a seat with a student asks first, then moves that student to Unassigned. | `seating/`, `pages/SeatPlanPage.jsx`, `components/SeatPlanGrid.jsx` |
| Attendance (FR-036 – FR-045) | "Take attendance" on Today's classes (or "Attendance" on a session, any past date) starts one class meeting per session per date with every ACTIVE student Present. Tap a seat to go Present (green, P) → Late (yellow, L) → Absent (red, A) → Excused (blue, E) → Present, with live counts; students without a seat (and online and field sessions) use a list. One "Save Attendance" button; past meetings can be opened and edited (each record keeps who changed it and when); "No Class" for holidays; dropped students are greyed out and left out of new meetings. | `attendance/`, `pages/AttendancePage.jsx`, `pages/SessionMeetingsPage.jsx` |
| Absence hours and drops (FR-046 – FR-051) | After every save, each student's absence hours are recomputed: the hours of each Absent session, plus the hours of every 3rd late (3rd, 6th, …, in date order); Excused and No Class count 0. 18 hours or more → DROPPED (back to ACTIVE if an edit brings it below 18). The section page lists At Risk students (12+ hours), highest first. The numbers 3, 18 and 12 are in `application.properties`. | `attendance/AbsenceCalculator.java`, `attendance/AbsenceHoursService.java`, `components/AtRiskCard.jsx` |
| Student attendance page (FR-059 – FR-061) | A student sees every class whose class list has their student ID: subject, section, professor, status, each meeting color-coded, total lates, lates counted as absences, absence hours and hours left before being dropped (18 minus hours, never below 0). | `student/StudentAttendanceService.java`, `components/StudentClassList.jsx` |

## Tech stack

- **Backend:** Java 17, Spring Boot 3.3, Maven, Spring Data JPA
- **Database:** PostgreSQL on Supabase (free plan)
- **Frontend:** React 19, Vite, React Router
- **External systems:** GitHub Sign-In (one-click login), Brevo (sign-in codes and notification emails), Cloudinary (excuse files)

## What you need installed

- JDK 17 or newer (`java -version`)
- Node.js 20 or newer (`node -v`)
- A free Supabase account (https://supabase.com)
- A CIT-U email address (`@cit.edu`) for signing in
- A GitHub account (only for "Sign in with GitHub")
- Git

Maven does not need to be installed: the project includes the Maven Wrapper (`.\mvnw.cmd`).

## Set up the database (one time)

1. Go to https://supabase.com/dashboard and click **New project**.
2. Name it `CheckedIn`, pick region **Southeast Asia (Singapore)**, and set a database
   password. Save the password somewhere safe.
3. When the project is ready, click **Connect** at the top and choose **Session pooler**.
   (Use the session pooler, not "Direct connection", because direct needs IPv6, which
   many home networks don't have.)
4. In the `backend` folder, copy `.env.example` to `.env` and fill in:
   - `DB_URL` → `jdbc:postgresql://<host>:5432/postgres?sslmode=require`
     (replace `<host>` with the pooler host, e.g. `aws-1-ap-southeast-1.pooler.supabase.com`)
   - `DB_USERNAME` → the user shown, e.g. `postgres.abcdefghijklmnop`
   - `DB_PASSWORD` → the password from step 2

Tables are created automatically by the backend (Hibernate) the first time it runs.
Free Supabase projects pause after about a week without use. If that happens, open the
dashboard and click **Restore project**.

## Set up Brevo for emails (one time)

CheckedIn emails users their 6-digit sign-in code (FR-001) and, later, absence warnings and
excuse results (FR-064 – FR-069). It sends them through **Brevo**, an email service with a free plan.

If a Brevo screen looks different from these steps, follow Brevo's own guides:
[Create a sender](https://help.brevo.com/hc/en-us/articles/208836149-Create-a-new-sender-From-name-and-From-email),
[Create an API key](https://help.brevo.com/hc/en-us/articles/209467485-Create-and-manage-your-API-keys).

### Step 1: Choose the sender address

The sender is the address the emails come "from". Use **an address made just for CheckedIn**,
for example a new Gmail account such as `checkedin.yourname@gmail.com`, so your personal address
is not shown to students. You must be able to open its inbox once, to verify it.

- **Don't use your `@cit.edu` address as the sender.** Only CIT-U's IT can allow Brevo to send
  emails for `cit.edu`. Without that, Outlook may treat the email as a fake CIT-U email.
- Brevo cannot prove that a free address like Gmail belongs to it, so it sends from one of its
  own `brevosend.com` addresses instead and keeps the name **CheckedIn**. In our test (Nov 2026),
  Outlook showed **From: CheckedIn** `<yourname@12345678.brevosend.com>` and the email arrived
  in the Inbox. That is normal.
  Sending from a domain you own gives the best delivery, but it costs money and is optional.

### Step 2: Create the account and verify the sender

1. Sign up for a free account at https://www.brevo.com. If Brevo asks you to complete your
   profile or confirm your account, do that first.
2. Open the **Senders** settings (Brevo groups them with domains and IPs) and add a sender:
   - **From name:** `CheckedIn`
   - **From email:** the address from Step 1
3. Brevo emails a code or a link to that address. Enter the code (or open the link) to verify it.

### Step 3: Create an API key

1. Open the API key settings. Brevo's [quickstart](https://developers.brevo.com/docs/quickstart)
   has a direct link.
2. On the **API keys** tab, click **Generate a new API key** and name it `CheckedIn backend`.
3. **Copy the key right away. Brevo shows it only once.** Make sure it is an **API key**,
   not an SMTP key.

### Step 4: Add the settings to `backend/.env`

Copy the Brevo lines from `backend/.env.example` into your `backend/.env` and fill them in:

```properties
BREVO_API_KEY=the key from Step 3
BREVO_SENDER_EMAIL=the verified address from Step 1
BREVO_SENDER_NAME=CheckedIn
```

The API key is a secret. Keep it only in `backend/.env`, which git ignores (NFR-011).
Without these settings the app still runs; it just cannot send emails.

The "Set your CheckedIn password" email (Increment 2) links to the frontend. Locally that is
`http://localhost:5173` and nothing needs to be set; on a deployed site, add `FRONTEND_URL=https://your-site` to
`backend/.env`.

### Step 5: Send a test email

In PowerShell, from the `backend` folder (keep the double quotes, PowerShell needs them):

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.main.web-application-type=none --checkedin.test-email-to=your.name@cit.edu"
```

Replace `your.name@cit.edu` with your own CIT-U address. The app starts, sends one email,
prints a line that starts with **TEST EMAIL SENT** (or **TEST EMAIL NOT SENT** and the reason),
and stops.

Then open your CIT-U Outlook:

- **In the Inbox:** Brevo works.
- **In Junk Email:** open it and mark it as **Not junk**. The sign-in page will remind users to
  check Junk if a code doesn't arrive (SRS 1.6).
- **Not there after a few minutes:** see Troubleshooting below.

## Set up GitHub sign-in (one time)

Users can also sign in with GitHub (FR-001) if their GitHub account has their `@cit.edu`
address added **and verified** (FR-002). For that, CheckedIn needs a GitHub **OAuth App**, which
gives a client ID and a client secret.

If a GitHub screen looks different from these steps, follow GitHub's own guide:
[Creating an OAuth app](https://docs.github.com/en/apps/oauth-apps/building-oauth-apps/creating-an-oauth-app).

### Step 1: Register the OAuth App

1. On GitHub, click your profile picture (top right) → **Settings** → **Developer settings**
   (bottom of the left sidebar) → **OAuth Apps** → **New OAuth App**. If it is your first app,
   the button says **Register a new application**.
2. Fill in:
   - **Application name:** `CheckedIn`
   - **Homepage URL:** `http://localhost:5173`
   - **Authorization callback URL:** `http://localhost:5173/login/oauth2/code/github` (exactly this)
3. Click **Register application**.

### Step 2: Copy the client ID and create a client secret

1. On the app's page, copy the **Client ID**.
2. Generate a new client secret and **copy it right away**. GitHub may not show it again.

### Step 3: Add them to `backend/.env`

Copy the GitHub lines from `backend/.env.example` into your `backend/.env` and fill them in:

```properties
GITHUB_CLIENT_ID=the Client ID from Step 2
GITHUB_CLIENT_SECRET=the client secret from Step 2
```

The client secret stays only in `backend/.env` (NFR-011). The browser never sees it: the backend
itself swaps GitHub's one-time code for a token (NFR-008). Restart the backend after the change.

### Step 4: Add your `@cit.edu` email on GitHub

On GitHub: **Settings** → **Emails** → add your `@cit.edu` address, then click the link in the
verification email GitHub sends you. It does not need to be your primary or public address, but it
must be **verified**: CheckedIn never trusts an unverified address.

### Step 5: Try it

Open http://localhost:5173, click **Sign in with GitHub**, and approve CheckedIn on GitHub's page.
You come back signed in with your `@cit.edu` email. Next time, GitHub skips the approval page.

When the frontend is deployed (Phase 12), add its address as another callback URL
(`https://<your-site>/login/oauth2/code/github`). GitHub allows several callback URLs per app.

## Choose the professors (FR-004)

There is no admin page. Professors are the email addresses listed in `backend/.env`;
everyone else who signs in is a student:

```properties
PROFESSOR_EMAILS=maria.santos@cit.edu,jose.reyes@cit.edu
```

- Separate addresses with commas. Capital letters and extra spaces don't matter.
- Restart the backend after changing the list (it reads `.env` only when it starts, and a restart
  also signs everyone out). The role is checked on **every request** (FR-008), so the change
  applies right away, without touching the database.

On their first sign-in, every user (both sign-in methods) types their first and last name.
The account is created only then (FR-003). Someone who signs in by email code and later with
GitHub keeps one account, because the same `@cit.edu` address identifies them.

## Run the project (Windows)

**1. Backend**

```bash
cd backend
.\mvnw.cmd spring-boot:run
```

The API runs on http://localhost:8080. Test it: http://localhost:8080/api/health

**2. Frontend** (in a second terminal)

```bash
cd frontend
npm install                 # first time only
npm run dev
```

Open http://localhost:5173 to sign in: enter your `@cit.edu` email, then the 6-digit code that
arrives by email (Brevo must be set up first, see above), or click **Sign in with GitHub**
(see "Set up GitHub sign-in").

To check the setup, open http://localhost:5173/setup. You should see **Backend: UP** and **Database: UP**.

## Running the backend tests

From the `backend/` folder (PowerShell):

```bash
cd backend
.\mvnw.cmd test
```

The tests need no database, no Brevo key and no GitHub app: repositories, Brevo (`EmailService`) and GitHub are
replaced by fakes, so they also run offline. At the end Maven prints a line like
`Tests run: 315, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`. To run one class only:
`.\mvnw.cmd test "-Dtest=CoreFeatureApiTest"`.

The Project Hardening tests of the core feature go through the real web layer (MockMvc, security rules, JSON errors):

| Test | What it checks | Expected |
|---|---|---|
| `CoreFeatureApiTest.saveAttendance_validRequest_returns200` | A professor saves attendance | 200 and the saved meeting as JSON |
| `CoreFeatureApiTest.saveAttendance_missingStatus_returns400WithJsonError` | A record without a status | 400 `{"message": "Every student needs a status."}` |
| `CoreFeatureApiTest.saveAttendance_unknownStatus_returns400WithJsonError` | A status that doesn't exist | 400 with a JSON message |
| `CoreFeatureApiTest.saveAttendance_notSignedIn_returns401WithJsonError` | No session cookie | 401 `{"message": "Please sign in first."}` |
| `CoreFeatureApiTest.saveAttendance_asStudent_returns403` | A student calls a professor endpoint | 403 |
| `CoreFeatureApiTest.getSection_anotherProfessorsSection_returns404` | A professor changes the ID to another professor's section | 404 "This section does not exist." |
| `CoreFeatureApiTest.listMeetings_noPageGiven_returnsFirstPageOf20` | Meetings list is paged | 200 `{ items, totalItems, totalPages }` |
| `CoreFeatureApiTest.cors_fromTheFrontend_isAllowedWithTheCookie` | CORS from `FRONTEND_URL` | allowed, with credentials |
| `CoreFeatureApiTest.cors_fromAnotherWebsite_isRefused` | CORS from any other site | 403, no CORS header |
| `EmailFailureApiTest.requestCode_brevoDown_returns503WithFriendlyMessage` | Brevo is down (mocked `EmailService`) | 503 "We couldn't send the email right now. Please try again in a few minutes.", unsent code deleted |
| `EmailFailureApiTest.requestCode_notACitEmail_returns400WithJsonError` | A non-CIT email asks for a code | 400 with a JSON message |

Frontend unit tests (helper functions, Node's built-in test runner):

```bash
cd frontend
npm test
```

## How we use Git branches

`main` only gets finished increments. Nobody commits to `main` or straight to `develop`:

1. **Feature branch:** each feature starts from `develop`, e.g. `git switch develop`, `git pull`,
   `git switch -c feature/user-profile`. Documentation-only work uses `docs/...`.
2. **Pull request into `develop`:** when the feature is done and tested, open a pull request into
   `develop`, merge it with **Create a merge commit** (not squash or rebase), and delete the feature branch.
3. **Release:** at the end of an increment, one pull request `develop` → `main` (e.g. "Increment 2
   release"), also merged with **Create a merge commit**.

`feature/room-layouts` holds unfinished Phase 3 work and is not merged until Phase 3 is done.

## Troubleshooting

| Problem | Fix |
|---|---|
| Frontend says "Cannot reach the backend" | Start the backend first and check it says `Started CheckedInApplication` |
| Backend fails with `password authentication failed` | Wrong `DB_PASSWORD` or `DB_USERNAME` in `backend/.env` (the username includes your project ref) |
| Backend fails with `Connection refused`, `UnknownHost`, or `Connection attempt failed` | Check `DB_URL`, use the Session pooler host, check your internet, and make sure the Supabase project is not paused |
| Backend fails with `Could not resolve placeholder 'DB_URL'` | `backend/.env` is missing. Copy it from `.env.example` |
| `JAVA_HOME is not set` | Install JDK 17+ and set `JAVA_HOME` to its folder |
| Port 8080 already in use | Stop the other app, or set `SERVER_PORT=8081` in `backend/.env` and update `frontend/vite.config.js` |
| New values in `.env` are ignored | Restart the backend and `npm run dev`. Both read `.env` only when they start |
| `TEST EMAIL NOT SENT: Brevo is not set up` | Add `BREVO_API_KEY` and `BREVO_SENDER_EMAIL` to `backend/.env` (see "Set up Brevo"), then run the test again |
| `Brevo rejected the email (401 UNAUTHORIZED)` | The API key is wrong: create a new **API key** (not an SMTP key) and paste it without spaces or quotes. If the backend log says Brevo doesn't recognize your IP address, authorize it from Brevo's email or under your name → **Security** → **Authorized IPs** |
| `Brevo rejected the email (400 BAD_REQUEST)` | Usually `BREVO_SENDER_EMAIL` is not a verified sender. Compare it with the address on Brevo's Senders page. The log line just above shows Brevo's own message |
| `Brevo rejected the email` with any other code | Read Brevo's own message in the log line just above it. New Brevo accounts sometimes need their profile completed or the account confirmed first |
| `Could not reach Brevo` | Check your internet connection and try again |
| The test email is in **Junk Email** | Mark it as **Not junk**. For better delivery, send from a domain you own and authenticate it in Brevo (optional) |
| Sign-in page says "Please use your CIT-U email address." | Only `@cit.edu` addresses can sign in (FR-002) |
| Sign-in page says "We couldn't send the code right now" | Brevo could not send the email. The backend log shows why; see the Brevo rows above |
| Sign-in page says "You asked for 3 codes in the last 15 minutes" | Use the newest code you received, or wait 15 minutes. Only the newest code works |
| You sign in, but after reloading the page you are signed out again | The session cookie is marked Secure. Chrome, Edge and Firefox should keep it on `http://localhost`; some browsers (such as Safari) may not. Try Chrome or Edge, or for local testing only add `SESSION_COOKIE_SECURE=false` to `backend/.env`. Never turn it off on the deployed site |
| GitHub says the `redirect_uri` is not associated with this application | The OAuth App's callback URL must be exactly `http://localhost:5173/login/oauth2/code/github`, and open the app at `http://localhost:5173` (not `127.0.0.1`) |
| Clicking **Sign in with GitHub** shows a GitHub error page (often a 404) | `GITHUB_CLIENT_ID` is missing or wrong in `backend/.env` (until it is set, the backend uses a placeholder). Restart the backend after changing it |
| After GitHub, the sign-in page says "Please use your CIT-U email address. Add your @cit.edu email…" | Your GitHub account has no **verified** `@cit.edu` address. Add it under GitHub **Settings** → **Emails** and click the link in GitHub's verification email |
| After GitHub, the sign-in page says "GitHub sign-in did not finish" | Try again. If it keeps happening, read the backend log line that starts with `GitHub sign-in failed`; a wrong `GITHUB_CLIENT_SECRET` shows up there |
| You land on the student page but should be a professor | Check that your address is in `PROFESSOR_EMAILS` in `backend/.env`, restart the backend, then sign in again |
| Opening `/professor` as a student (or `/student` as a professor) jumps back to your own page | That is on purpose: each role only sees its own pages, and the backend answers 403 to the other role (FR-008) |
| The name form says only letters are allowed | Names may contain letters (ñ and accents are fine), spaces, hyphens (-), apostrophes (') and periods (.). Remove numbers and other symbols |
| A student linked the wrong student ID | Students can't change it themselves, and there is no admin page. In the Supabase table editor, right-click that student's `student_number` cell and choose **Set to NULL** (never type `NULL`); the page asks for the ID again |
| The table editor refuses a `student_number` with `users_student_number_format` | The database only accepts a real NULL or an ID in the format `00-0000-000` (a CHECK rule, so a typed `NULL` can't be saved as text). To empty the cell, use **Set to NULL** instead of typing |
| A student sees "This student ID is already linked to another account" | Another account already uses that ID. In the Supabase table viewer, search `users` for that `student_number` to see which account has it |
| The table editor refuses a class session with `class_sessions_day_monday_to_saturday` or `class_sessions_end_after_start` | The database only accepts sessions from `MONDAY` to `SATURDAY` (in capital letters, full names) whose `end_time` is later than the `start_time` (CHECK rules, FR-012, FR-013). Add or remove sessions on the section page instead |
| The table editor refuses a change with `class_sessions_layout_only_in_person_or_hybrid` or `class_sessions_in_person_or_hybrid_needs_layout` | Only in-person and hybrid sessions may have a `layout_id`, and they must have one (FR-015). Choose layouts on the section page instead |
| The table editor refuses a seat with `seats_unique_label_per_layout`, `seats_label_only_on_usable_cells` or `seats_one_cell_per_spot` | One layout can't use the same seat number twice, only seats and workstations have a number, and each grid spot has one cell (FR-018, FR-019). Change layouts in the layout builder (**Room layouts** on the professor dashboard) instead |
| "There is already a layout for NGE207" | Room names are unique and layouts are shared (FR-021). Search for the room under **Room layouts** and use that layout for your sessions; only the professor who drew it can change it |
