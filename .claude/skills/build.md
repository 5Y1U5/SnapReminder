# Build and Test Skill

Build, test, and verify the Android project.

## Usage
```
/build [target]
```

## Targets
- `debug` - Build debug APK (default)
- `release` - Build release APK
- `test` - Run unit tests
- `lint` - Run lint checks
- `all` - Run test, lint, then build

## Workflow

### 1. Pre-build Checks
- Verify `local.properties` exists
- Check for uncommitted changes
- Ensure dependencies are synced

### 2. Build Process
```bash
# Debug build
./gradlew assembleDebug

# Release build
./gradlew assembleRelease

# Run tests
./gradlew test

# Lint check
./gradlew lint
```

### 3. Post-build
- Report build status
- List any warnings or errors
- Show APK location if successful

## Error Handling
- If build fails, analyze error logs
- Suggest fixes for common issues
- Do not auto-fix without user confirmation
