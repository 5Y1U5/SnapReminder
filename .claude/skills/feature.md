# Feature Implementation Skill

Implement new features following project architecture.

## Usage
```
/feature <feature_name>
```

## Workflow

### 1. Planning (Always Start Here)
- Enter Plan Mode
- Analyze requirements
- Identify affected layers (data/domain/presentation)
- List files to create/modify
- Get user approval

### 2. Implementation Order
Follow Clean Architecture layers:

```
1. Domain Layer (innermost)
   └── Models, Use Cases, Repository Interfaces

2. Data Layer
   └── Room Entities, DAOs, Repository Implementations

3. Presentation Layer (outermost)
   └── ViewModels, Compose UI, Navigation
```

### 3. File Naming Conventions
```
Models:      Reminder.kt, ReminderState.kt
Use Cases:   CreateReminderUseCase.kt
Entities:    ReminderEntity.kt
DAOs:        ReminderDao.kt
Repos:       ReminderRepository.kt, ReminderRepositoryImpl.kt
ViewModels:  MainViewModel.kt
Screens:     MainScreen.kt, ReminderListScreen.kt
Components:  TimePickerWheel.kt, QuickTabBar.kt
```

### 4. Testing Strategy
- Unit tests for Use Cases
- ViewModel tests with fake repositories
- UI tests for critical user flows

### 5. Commit Strategy
- One commit per logical unit
- Format: `feat(scope): description`
- Example: `feat(notification): add full-screen intent`

## Common Features Reference

### Adding a New Screen
1. Create Screen composable in `presentation/screens/`
2. Create ViewModel in `presentation/viewmodels/`
3. Add to Navigation graph
4. Connect to repository via use case

### Adding a New Database Table
1. Create Entity in `data/local/entities/`
2. Create DAO in `data/local/dao/`
3. Update AppDatabase
4. Create migration if needed
5. Update repository

### Adding Notification Type
1. Define channel in NotificationHelper
2. Create notification builder
3. Handle PendingIntent
4. Test on various Android versions
