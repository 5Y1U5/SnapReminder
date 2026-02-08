# Phase Management Skill

Manage and execute development phases for SnapReminder.

## Usage
```
/phase [command] [phase_number]
```

## Commands
- `status` - Show current phase status
- `start <n>` - Begin phase n
- `complete <n>` - Mark phase n as complete
- `plan <n>` - Show detailed plan for phase n

## Phase Definitions

### Phase 1: Local Notification & UI
**Goal:** Basic reminder functionality with local notifications

Tasks:
1. Initialize Android project with Jetpack Compose
2. Set up Room database for reminders
3. Create main UI (time picker, quick tabs, register button)
4. Implement local notification scheduling
5. Add reminder list view
6. Implement smart history (past input suggestions)

Deliverables:
- Working reminder creation
- Basic notification delivery
- Persistent storage

### Phase 2: Full-Screen Notification
**Goal:** Android full-attention notification system

Tasks:
1. Implement Full-Screen Intent for lock screen
2. Create full-screen notification activity
3. Handle notification permissions (Android 13+)
4. Add snooze (5 min) and dismiss buttons
5. Implement smart notification logic (heads-up vs full-screen)

Deliverables:
- Full-screen notifications on lock screen
- Heads-up notifications when unlocked
- Snooze functionality

### Phase 3: Google Play Billing
**Goal:** Premium subscription and one-time purchase

Tasks:
1. Set up Google Play Billing Library
2. Create billing repository
3. Implement purchase flow UI
4. Set up Firebase Functions for verification
5. Sync subscription status with Firestore
6. Gate premium features based on status

Deliverables:
- Working subscription flow
- Lifetime purchase option
- Feature gating logic

### Phase 4: Auto-Cleanup & Widgets
**Goal:** Maintenance automation and home screen access

Tasks:
1. Implement WorkManager for daily cleanup (midnight)
2. Delete completed/expired reminders
3. Create home screen widget
4. Premium widget with quick-add
5. Widget configuration activity

Deliverables:
- Automatic reminder cleanup
- Basic widget (free)
- Premium widget (paid)

## Workflow
1. Always use Plan Mode before starting a phase
2. Break tasks into small commits
3. Test each feature before moving on
4. Update CLAUDE.md phase status when complete
