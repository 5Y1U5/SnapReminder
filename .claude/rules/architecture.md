# Architecture Rules

## Clean Architecture Layers

```
┌─────────────────────────────────────┐
│         Presentation Layer          │
│   (UI, ViewModels, Navigation)      │
├─────────────────────────────────────┤
│           Domain Layer              │
│   (Use Cases, Models, Interfaces)   │
├─────────────────────────────────────┤
│            Data Layer               │
│   (Room, Repositories, API)         │
└─────────────────────────────────────┘
```

## Dependency Flow
- Presentation → Domain → Data
- Inner layers do not know about outer layers
- Use interfaces for dependency inversion

## Package Structure
```
com.snapreminder/
├── SnapReminderApp.kt          # Application class
├── MainActivity.kt             # Single Activity
│
├── data/
│   ├── local/
│   │   ├── AppDatabase.kt
│   │   ├── dao/
│   │   │   └── ReminderDao.kt
│   │   └── entities/
│   │       └── ReminderEntity.kt
│   ├── remote/
│   │   └── FirestoreService.kt
│   └── repository/
│       └── ReminderRepositoryImpl.kt
│
├── domain/
│   ├── model/
│   │   └── Reminder.kt
│   ├── repository/
│   │   └── ReminderRepository.kt
│   └── usecase/
│       ├── CreateReminderUseCase.kt
│       ├── GetRemindersUseCase.kt
│       └── DeleteReminderUseCase.kt
│
├── presentation/
│   ├── navigation/
│   │   └── NavGraph.kt
│   ├── screens/
│   │   ├── main/
│   │   │   ├── MainScreen.kt
│   │   │   └── MainViewModel.kt
│   │   └── settings/
│   │       └── SettingsScreen.kt
│   ├── components/
│   │   ├── TimePickerWheel.kt
│   │   └── QuickDateTabs.kt
│   └── theme/
│       └── Theme.kt
│
├── notification/
│   ├── NotificationHelper.kt
│   ├── AlarmScheduler.kt
│   └── FullScreenNotificationActivity.kt
│
├── billing/
│   ├── BillingManager.kt
│   └── PremiumState.kt
│
└── di/
    └── AppModule.kt            # Hilt modules
```

## ViewModel Pattern
```kotlin
@HiltViewModel
class MainViewModel @Inject constructor(
    private val createReminder: CreateReminderUseCase,
    private val getReminders: GetRemindersUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    fun onAction(action: MainAction) {
        when (action) {
            is MainAction.CreateReminder -> createReminder(action.reminder)
            // ...
        }
    }
}
```

## Use Case Pattern
```kotlin
class CreateReminderUseCase @Inject constructor(
    private val repository: ReminderRepository,
    private val scheduler: AlarmScheduler
) {
    suspend operator fun invoke(reminder: Reminder): Result<Long> {
        val id = repository.insert(reminder)
        scheduler.schedule(id, reminder.scheduledAt)
        return Result.success(id)
    }
}
```

## Repository Pattern
```kotlin
// Domain layer - interface
interface ReminderRepository {
    fun getAll(): Flow<List<Reminder>>
    suspend fun insert(reminder: Reminder): Long
    suspend fun delete(id: Long)
}

// Data layer - implementation
class ReminderRepositoryImpl @Inject constructor(
    private val dao: ReminderDao
) : ReminderRepository {
    override fun getAll(): Flow<List<Reminder>> =
        dao.getAll().map { entities -> entities.map { it.toDomain() } }
}
```
