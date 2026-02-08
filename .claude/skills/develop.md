# Development Workflow Skill

General development workflow for SnapReminder.

## Usage
```
/develop [command]
```

## Commands
- `init` - Initialize Android project from scratch
- `sync` - Sync Gradle and check dependencies
- `clean` - Clean build artifacts
- `status` - Show project and git status

## Project Initialization (/develop init)

### 1. Create Android Project Structure
```bash
# This would typically be done via Android Studio
# But we maintain the structure here
```

### 2. Required Dependencies (build.gradle.kts)
```kotlin
dependencies {
    // Core
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")

    // Compose
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // Hilt
    implementation("com.google.dagger:hilt-android:2.50")
    ksp("com.google.dagger:hilt-compiler:2.50")
    implementation("androidx.hilt:hilt-navigation-compose:1.1.0")

    // Google Play Billing
    implementation("com.android.billingclient:billing-ktx:6.1.0")

    // Firebase
    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
    implementation("com.google.firebase:firebase-firestore-ktx")

    // WorkManager
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.0")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
}
```

### 3. Required Permissions (AndroidManifest.xml)
```xml
<uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM"/>
<uses-permission android:name="android.permission.USE_FULL_SCREEN_INTENT"/>
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED"/>
<uses-permission android:name="com.android.vending.BILLING"/>
```

## Git Workflow

### Branch Naming
- `feature/phase-1-basic-ui`
- `feature/notification-system`
- `fix/alarm-not-firing`

### Commit Messages
```
feat(ui): add time picker component
fix(notification): handle API 33 permission
refactor(data): migrate to Room 2.6
docs: update README with setup instructions
```

## Development Cycle

1. **Plan** - Enter plan mode, analyze requirements
2. **Implement** - Write code following architecture rules
3. **Test** - Run unit tests, manual testing
4. **Review** - Check code quality, lint
5. **Commit** - Small, focused commits
6. **Repeat**

## Troubleshooting

### Gradle Sync Issues
```bash
./gradlew clean
./gradlew --refresh-dependencies
```

### Compose Preview Not Working
- Invalidate caches (Android Studio)
- Check Compose compiler version matches Kotlin version

### Notification Not Showing
- Check notification channel exists
- Verify permissions granted
- Test on physical device (emulator may have issues)
