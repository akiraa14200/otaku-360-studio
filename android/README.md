# OTAKU PAGE STUDIO — Native Android

This directory contains the native Kotlin/Jetpack Compose application. The existing root web application and Vercel API are intentionally preserved.

## Stack
- Kotlin 2.2.21 and Jetpack Compose
- Material 3 and Navigation Compose
- MVVM-ready screen and data boundaries
- Room project/page/layer persistence foundation
- DataStore, WorkManager and Coil dependencies prepared

## Build requirements
- Android Studio with JDK 17
- Android SDK 36
- Gradle 8.13

Open this `android` directory as the Gradle project in Android Studio. Generate the Gradle wrapper from Android Studio or with Gradle 8.13, then run `assembleDebug`.

## Implementation status
Phase 1 establishes the Android application, theme, six-section navigation and initial Room schema. Screens are intentionally foundation-level, not represented as finished editors. Subsequent phases add repositories, functional project workflows, editor interactions, provider verification and export.
