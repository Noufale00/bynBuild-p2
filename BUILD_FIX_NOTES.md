# Build fix: JVM target mismatch

The GitHub Actions failure reported that Java compilation targeted JVM 1.8 while Kotlin compilation targeted JVM 17.

The Android module now explicitly aligns both compilers to Java/JVM 17 in `app/build.gradle`:

- `compileOptions.sourceCompatibility = JavaVersion.VERSION_17`
- `compileOptions.targetCompatibility = JavaVersion.VERSION_17`
- `kotlinOptions.jvmTarget = '17'`

The workflow already provisions JDK 17 and Gradle 8.9. Commit and push this updated project, then rerun **Android APK Build** in GitHub Actions.

This source change addresses the exact reported compatibility error. A successful APK build still needs to be confirmed by running the workflow in GitHub Actions.
