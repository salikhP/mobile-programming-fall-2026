# Homework 03 - Persistent Library

An Android library app built with Kotlin, Jetpack Compose, MVVM, Navigation Compose, and Room. 
Extends Homework02 with persistent storage, book details, editing, confirmed deletion, and a loan workflow.

## Features

- Browse books, search by title or author, and filter by genre.
- Create and edit books with input validation; confirm before deleting.
- Borrow books through borrower entry and checkout confirmation, then record returns.
- View dated loan history, availability, and checkout/return statistics.
- Retain books and loans after restarting; update screens automatically through Room Flow and ViewModel StateFlow.

Borrowed books cannot be checked out again or deleted until returned.

## Loan workflow

| Confirm checkout | Active loan | Completed return |
| --- | --- | --- |
| <img src="screenshots/loan-review.png" alt="Review borrower and confirm checkout" width="260"> | <img src="screenshots/loan-active.png" alt="Active loan with borrower and checkout date" width="260"> | <img src="screenshots/loan-returned.png" alt="Available book with completed loan history" width="260"> |

## Run

1. Open `homework03` in Android Studio and sync Gradle.
2. Select a device or emulator running Android API 24 or newer.
3. Run `app` (**Library 03**). A sample catalog is created on first launch.

## Build and test

Requires JDK 25 and Android SDK 37. Instrumented tests require a connected device or emulator.

```sh
./gradlew assembleDebug
./gradlew connectedDebugAndroidTest lintDebug
```

Tests cover CRUD, validation, loan transitions, persistence, form restoration, and UI interactions.
