# Project Landscape — World Clock App

> **Common Rules:** Always follow `.agents/rules/PROJECT_COMMON_RULES.md` (auto-synced from `4. Apps/PROJECT_COMMON_RULES.md`). This file holds **only World Clock–specific** rules, architecture map, and branding.

---

## 1. App Identity
| Field | Value |
| :--- | :--- |
| **App Name** | World Clock App |
| **Application ID / Namespace** | `com.aistudio.worldclock.mzvqkx` (source namespace currently `com.example`) |
| **GitHub Repository** | `https://github.com/wizhy-apps/world-clock` |
| **Active Branch** | `main` (also has `backup-v1-release`) |
| **Version / SDKs** | `1.0.0` • `minSdk = 24`, `compileSdk = 36`, `targetSdk = 36` |
| **Status** | Cloned (Active — included with all apps) |

---

## 2. App-Specific Rules & Branding
- **Package Note:** `applicationId` is currently `com.aistudio.worldclock.mzvqkx` — confirm final `in.wizhy.*` / `com.wizhy.*` ID before Play Store release.
- **Timezone Accuracy:** Use `java.time` zone rules cleanly for DST, smart time comparison, meeting planner, and converter features.
- **Launcher Icon / Logo:** Follows the global WebP 12-asset rule in `PROJECT_COMMON_RULES.md`.
- **Backups:** Note existing repo has `backup_*` phase folders from earlier work; do not commit new backup folders going forward.

---

## 3. Repository & Package Map
Source root: `app/src/main/java/com/example/`

| Package | Responsibility |
| :--- | :--- |
| `data/` | Saved cities, timezones, preferences |
| `ui/` | Core clocks, smart time, meeting planner, converter, `components/`, `theme/` |
| `util/` | Timezone conversion & formatting helpers |
| `widget/` | World clock home screen widget |

---

## 4. Build & Test Commands
```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
```

---

## 5. Docs Pointer
- **Change History:** `CHANGELOG.md` (created 2026-12-20)
- **Notes:** No `docs/` folder yet; add `ARCHITECTURE.md` / `TESTING.md` as features are finalized.
