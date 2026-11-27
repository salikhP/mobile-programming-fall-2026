# Homework 04 - Library with Online Discovery

An Android library app that extends [Homework 03](../homework03/README.md) with online book search through [Open Library](https://openlibrary.org/).

## Features

- Search online by title, author, or subject and browse matching books.
- View authors, first publication year, and edition count.
- Add a result to your library: review the title and author, enter pages and genre, then save.
- Edit, borrow, return, and delete saved books using the existing library features.
- Keep saved books and loan history available offline. Online search requires internet access; no API key is needed.

## Online discovery

| Search results | Add to library |
| --- | --- |
| <img src="screenshots/results.png" alt="Online book search results" width="260"> | <img src="screenshots/import.png" alt="Add an online book to the local library" width="260"> |

## Run

1. Open `homework04` in Android Studio and sync Gradle.
2. Select a device or emulator running Android API 24 or newer.
3. Run `app` (**Library 04**).
4. Tap **Discover online books** to search and add books.

## Build and test

Requires JDK 25 and Android SDK 37. Instrumented tests require a connected device or emulator.

```sh
./gradlew assembleDebug testDebugUnitTest
./gradlew connectedDebugAndroidTest lintDebug
```
