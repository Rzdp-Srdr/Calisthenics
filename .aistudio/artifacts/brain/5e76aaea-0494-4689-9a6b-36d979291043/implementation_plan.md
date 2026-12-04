# Live Camera Stickman, Upfront Duration-Gated Skills, Linked Admin (`RAJ02347`), User Bans, Bug Inbox & Post-Login Card

Deliver a synchronized corner-PiP stickman coach inside the live camera view, replace manual skill installation with an upfront 12-skill catalog gated strictly by completed stage practice durations, lock the `RAJ02347` admin identity to a single Google account with zero login hints, empower that admin with an all-users Ban/Unban directory and Profile "Receive Bugs" inbox, and display a sleek post-login **Follow Developer** popup card after all login and onboarding steps finish.

## User Review & Critical Decisions

> [!IMPORTANT] All architecture and UX decisions below incorporate your Phase 1 answers and your screenshot revision request.

- **Post-Login "Follow Developer" Popup Card (Confirmed)**: After completing all login and onboarding steps and entering the home screen, a centered modal card displays the **AI Calisthenics** app logo (`app_logo`), app name (`AI Calisthenics`), version pill, a warm **Welcome message** from the team, and a **Follow Developer** card featuring **Instagram only** (`@onlybout.raj`)—with no profile photo and no GitHub, Twitter, Buy Me a Coffee, Patreon, or UPI links.
- **Live Camera Corner PiP + 3s Angle Cycling (Confirmed)**: Active camera tracking renders a compact semi-transparent AI Stickman overlay card in the corner performing the active movement synchronously while automatically switching between `FRONT` and `SIDE` views every 3 seconds.
- **Upfront 12-Skill Catalog with Duration-Gated Unlocks (Confirmed)**: All 12 calisthenics skills appear immediately with dedicated **Open** and one-tap **Download** buttons, while stages enforce timed practice (countdown timer or live camera practice time) before any stage can be marked complete to unlock the next step.
- **Google Sign-In + Permanent `RAJ02347` Admin Binding (Confirmed)**: No admin ID hint or prefill appears on login or onboarding; claiming the exact `RAJ02347` handle requires an active Google Sign-In and permanently links admin authority (`adminRole = true`) to that Gmail UID in Firestore so no second account or slight typo (`RAJ023478`) can claim it.
- **Full-App Admin Ban & Profile Bug Inbox (Confirmed)**: Admin sees an all-users moderation directory in Profile to ban or unban accounts (blocking the entire app behind a suspension screen for banned users), while regular users see **Report Bug** in Profile and Admin exclusively sees **Receive Bugs**.

---

## 1. Overview & Core Concept

- **What It Does**:
  - Upgrades live pose tracking with a continuous visual AI form mirror rotating between front and side form cues every 3 seconds.
  - Simplifies skill discovery into instant browse/download cards while preventing users from skipping skill progression without putting in the required training time per stage.
  - Secures platform administration under an unadvertised, single-owner `RAJ02347` Google claim with full-app moderation and a direct user-to-admin bug reporting channel.
- **Target Audience / Persona**: Athletes practicing calisthenics skills with live camera feedback, plus the sole app administrator (`RAJ02347`) managing community safety and troubleshooting user reports.
- **Key Value**: Athletes always see proper front/side form in real time and earn skill unlocks legitimately through timed effort, while community moderation and bug triage stay integrated without exposing admin credentials to the public.

---

## 2. User Experience & Visual Design

### Key User Flows

1. **Live Camera AI Stickman Mirror & 3-Second Angle Switching**:
   - User launches Live Camera from Home, Workout, Learn, or a Skill stage.
   - Alongside the full-screen camera feed and white skeletal joint overlay, a dark-glass corner PiP frame (`120dp × 144dp`) displays the AI stickman actively performing the movement.
   - Every 3,000 ms, a smooth pill indicator swaps `FRONT` ↔ `SIDE` automatically so the user observes both frontal alignment and side-profile depth/posture without leaving their set.
2. **Upfront Skills & Duration-Gated Unlocking**:
   - Opening the **Skills** tab shows all 12 calisthenics skills immediately—no manual search-and-install step first.
   - Every skill card displays difficulty tier, realistic week/month timeline, progress bar, an **Open** button, and a **Download** button (available across Handstand and all 11 other roadmaps).
   - Inside an opened skill, Stage 1 starts active while Stages 2+ remain locked. Starting the stage **Practice Timer** (or completing timed **Live Camera** sets) accumulates verified practice seconds for that stage; the **Complete & Unlock Next** action stays disabled with live remaining time (`e.g., 120s left`) until the stage's required duration is fulfilled.
3. **Clean Google Sign-In, Shuffle-Icon Onboarding & Post-Login Card**:
   - **Login Screen**: Cleanly offers **Continue with Google** and **Continue with Name Only**, with all admin references/placeholders removed.
   - **Onboarding Sequence**: After Google authentication, Step 1 asks **"What should we call you?"** (display name). On the `@username` step, a random handle is pre-populated and a crisp **Shuffle** icon button (`Icons.Default.Shuffle`) replaces text labels to roll new handles.
   - Typing exact `RAJ02347` during Google onboarding validates against Firestore's atomic admin lock; if unclaimed, it binds `RAJ02347` to that Google account/email, grants the Admin Badge, and enables Admin tools. Any subsequent account trying `RAJ02347` receives an immediate red shake rejection, and variants like `RAJ023478` are treated strictly as ordinary usernames.
   - **Post-Login "Follow Developer" Popup Card**: Right after completing all login and onboarding steps upon entering the main dashboard, a rounded modal card pops up featuring the **AI Calisthenics** app logo (no profile photo), app title, version pill (`1.0`), a friendly welcome message from the creators, and a **Follow Developer** card with **Instagram only** (`@onlybout.raj`) plus a clean continue button—excluding all donation/support links and extra social rows.
4. **Admin Moderation, Banned Gate & Bug Reporting**:
   - **Normal Users (Profile)**: See a **Report Bug** card with category chips and message field to send issue reports directly to the admin inbox.
   - **Admin Only (Profile)**: "Report Bug" is hidden and replaced by two dedicated sections:
     - **Receive Bugs Box**: Live stream of submitted bug reports showing sender nickname, `@username`, UID, category, description, timestamp, and **Mark Fixed / Reopen** controls.
     - **All-Users Moderation & Ban Panel**: Searchable list of every registered user where the admin selects a user, inspects their profile details, and taps **Ban User** (with optional reason) or **Unban User**.
   - **Banned Users**: A real-time listener detects active suspension anywhere in the app and locks the interface behind a dedicated **Account Suspended** screen displaying the reason and a **Sign Out** button.

### Visual Identity & Layout

- **Theme**: Obsidian Dark (`#060A11` canvas, `#0F1623` elevated cards) paired with Electric Cyan (`#00E5FF`) primary actions, Champion Gold (`#FFB800`) admin/tier highlights, Emerald Pulse (`#00E676`) completion indicators, and Coral Alert (`#FF5252`) locks, bans, and error feedback.
- **Edge-to-Edge & Accessibility**: All overlays, PiP cards, and modal sheets honor `WindowInsets.safeDrawing` and minimum `48dp` interactive targets.

---

## 3. Key Product Decisions & Trade-Offs

- **Single-Document Atomic Admin Lock (`/adminClaim/primary`)**:
  - *Chosen Approach*: Store the single owner's UID, Gmail, and `raj02347` claim inside an immutable Firestore `/adminClaim/primary` document alongside `/usernames/raj02347`, enforced server-side in Firestore Security Rules.
  - *Why*: Eliminates any reliance on client-side secrets or hardcoded admin hints, guarantees `RAJ02347` cannot be hijacked once linked to a Gmail account, and survives reinstalls or new devices when signing back in with that same Gmail.
  - *Alternatives Considered*: Email allowlist only (rejected so claiming explicitly happens only when entering `RAJ02347`, while still binding cleanly to that Google account afterward).
- **Separate `/bannedUsers/{uid}` Enforcement + Public Profile Mirror**:
  - *Chosen Approach*: Maintain authoritative ban records in `/bannedUsers/{uid}` (writable exclusively by the verified admin) and mirror `banned` state to `publicProfiles/{uid}` so users cannot clear their own ban flag.
  - *Why*: Prevents non-admin clients from bypassing bans via profile writes and ensures instant real-time enforcement.
- **Stage Practice Timer Thresholds**:
  - *Chosen Approach*: Track `practicedSeconds` and `requiredSeconds` per skill stage (persisted locally + synced in Firestore `stagesJson`), incremented by both the built-in stage countdown timer and saved Live Camera sessions.
  - *Why*: Users cannot bypass skill locks simply by tapping a checkbox; only genuine timed practice or camera sets satisfy the unlock gate.

---

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

```
┌─────────────────────────────────────────────────────────────────────────┐
│                             MainActivity                                │
│   Auth Gate -> Onboarding (Name -> Equip -> Gender -> Level -> Shuffle) │
│   Post-Login "Follow Developer" Popup Card (Shown once after login flow)│
│   Real-time Ban Observer ──► Locked Suspended Screen if banned == true  │
└───────────────┬─────────────────────────────────────────┬───────────────┘
                │                                         │
                ▼                                         ▼
┌───────────────────────────────┐         ┌───────────────────────────────┐
│   Training & Live Coaching    │         │  Profile, Admin & Bug Inbox   │
│                               │         │                               │
│ • LiveCameraTrackerScreen     │         │ • Standard User View:         │
│   └─ Corner PiP Stickman      │         │   └─ Report Bug Composer      │
│      (3s FRONT ↔ SIDE cycle)  │         │                               │
│ • Upfront 12-Skill Catalog    │         │ • Verified Admin (RAJ02347):  │
│   ├─ One-tap Open & Download  │         │   ├─ Receive Bugs Stream      │
│   └─ Stage Practice Timer     │         │   └─ All-Users Ban / Unban    │
│      (Locks next stage until  │         │      Directory                │
│       requiredSeconds met)    │         │                               │
└───────────────┬───────────────┘         └───────────────┬───────────────┘
                │                                         │
                └────────────────────┬────────────────────┘
                                     ▼
┌─────────────────────────────────────────────────────────────────────────┐
│             Firestore Security Rules & Named DB Instance                │
│                                                                         │
│  /adminClaim/primary (create once via Google + exact RAJ02347; lock)    │
│  /usernames/{lower}  (raj02347 guarded by adminClaim ownership)         │
│  /bannedUsers/{uid}  (admin-only write; owner/admin read)               │
│  /bugReports/{id}    (auth user create; admin list/resolve)             │
│  /publicProfiles/{uid} (admin-only ban fields; user XP/level fields)    │
└─────────────────────────────────────────────────────────────────────────┘
```

### Data Model & State

- **Skill Stages**: Extend stage serialization (`SkillStage`) with `requiredSeconds` and `practicedSeconds` so timed practice persists across sessions and triggers automatic stage completion readiness once `practicedSeconds >= requiredSeconds`.
- **Admin Claim & Security**: Replace hardcoded admin email/ID constants and onboarding auto-fills with dynamic Firestore verification (`adminClaim/primary` + `usernames/raj02347`), enforcing exact normalized match `raj02347` (rejecting any suffix/variant like `raj023478` from receiving `adminRole`) and requiring verified Google Auth.
- **Ban State & Bug Reports**:
  - `BanRecordDoc` (`/bannedUsers/{uid}`): `targetUid`, `targetNickname`, `targetUsername`, `reason`, `bannedAtMs`, `bannedByUid`, `createdAt`, `updatedAt`.
  - `BugReportDoc` (`/bugReports/{reportId}`): `reporterUid`, `reporterName`, `reporterUsername`, `reporterShortUid`, `category`, `description`, `status` (`OPEN` / `RESOLVED`), `createdAt`, `updatedAt`, `updatedAtClientMs`.
- **Validation & Parity**: Update Firestore Security Rules and intermediate schema alongside full Node emulator rule tests (`firestore.test.js`) before deploying rules and verifying Android Kotlin compilation (`gradle` / `compile_applet`).
