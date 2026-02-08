# SnapReminder

## Project Overview
A minimalist Android reminder app focused on speed and reliability.
Personal use first, potential public release later.

**Slogan:** "Snap, Remind, Clean"

## Core Values
1. **Snap Action** - 3-second setup without interrupting thought flow
2. **Full-Attention** - Full-screen notifications that can't be missed
3. **No Debris** - Auto-cleanup of completed reminders

## Tech Stack
- **Language:** Kotlin
- **UI:** Jetpack Compose
- **Local DB:** Room
- **Min SDK:** API 26 (Android 8.0)

## Architecture
- MVVM with Clean Architecture
- Single Activity with Compose Navigation
- Repository Pattern for data access

## Development Phases
| Phase | Description | Status |
|-------|-------------|--------|
| 1 | Local notification logic and UI | Done |
| 2 | Full-screen notification with permissions | Done |
| 3 | Auto-cleanup engine (WorkManager) | Done |

## Key Directories
```
app/
├── src/main/java/com/snapreminder/
│   ├── data/          # Room DB, repositories
│   ├── domain/        # Use cases, models
│   ├── presentation/  # Compose UI, ViewModels
│   └── notification/  # Notification logic
├── src/main/res/
└── build.gradle.kts
```

## Commands
- Build: `./gradlew assembleDebug`
- Test: `./gradlew test`
- Lint: `./gradlew lint`

## Coding Standards
- Follow Kotlin coding conventions
- Use Compose best practices (state hoisting, etc.)
- Comments in English
- Commit messages in Japanese OK

## Future Considerations (if publishing)
- Google Play Billing for premium features
- Widgets for quick access
- Ad integration
