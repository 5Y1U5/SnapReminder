# Android Development Rules

## Jetpack Compose

### State Management
- Use `remember` for UI state
- Use `rememberSaveable` for state that survives configuration changes
- Hoist state to the nearest common ancestor
- Use `StateFlow` in ViewModels, collect with `collectAsState()`

### Composable Best Practices
```kotlin
// Good: Stateless composable
@Composable
fun ReminderItem(
    reminder: Reminder,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
)

// Good: State hoisting
@Composable
fun TimePickerScreen(
    selectedTime: LocalTime,
    onTimeChange: (LocalTime) -> Unit
)
```

### Performance
- Use `key` parameter in `LazyColumn` items
- Extract non-UI lambdas outside composables
- Use `derivedStateOf` for computed values

## Room Database

### Entity Design
```kotlin
@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val scheduledAt: Long,  // Use epoch millis
    val isCompleted: Boolean = false
)
```

### DAO Patterns
- Return `Flow<List<T>>` for observable queries
- Use `suspend` for one-shot operations
- Include proper indexes for queried columns

## Notifications

### Channels (API 26+)
```kotlin
// Create channel once at app start
val channel = NotificationChannel(
    CHANNEL_ID,
    "Reminders",
    NotificationManager.IMPORTANCE_HIGH
)
```

### Permissions (API 33+)
```kotlin
// Must request POST_NOTIFICATIONS permission
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    requestPermission(Manifest.permission.POST_NOTIFICATIONS)
}
```

## Google Play Billing

### BillingClient Lifecycle
- Connect in `onCreate`, disconnect in `onDestroy`
- Handle `BillingResult` codes properly
- Verify purchases on backend (Firebase Functions)

### Product IDs
```kotlin
const val SKU_MONTHLY = "snapreminder_premium_monthly"
const val SKU_LIFETIME = "snapreminder_premium_lifetime"
```

## Error Handling
- Use `Result<T>` or sealed classes for operation results
- Log errors with proper tags
- Never expose raw exceptions to UI
