# Android ElasticLayout

A custom Android ViewGroup that manages horizontal space allocation between two logical areas:
- **Elastic Area**: Main content that can be compressed when space is limited
- **Follower Area**: Secondary content that maintains its full width

This library is useful for creating responsive layouts where you want to preserve important content (the follower) while allowing other content (the elastic) to expand or compress based on available space.

## Features

- Smart space allocation between elastic and follower child views
- Automatic width calculation based on available space
- Support for XML attributes (`layout_elastic`, `layout_follower`) to designate child roles
- Fallback to index-based role assignment (first child = Elastic, second = Follower)
- Handles child visibility changes gracefully
- Minimum SDK 21 (Android 5.0)

![screenshot1](./screenshot1.jpg)

## Project Structure

```
Android-ElasticLayout/
├── ElasticLayout/          # Main library module
│   └── src/main/
│       └── java/io/github/xesam/android/elastic/
│           └── ElasticLayout.kt
└── app/                    # Example application module
    └── src/main/
        ├── java/io/github/xesam/android/elastic/example/
        │   └── MainActivity.kt
        └── res/layout/
            └── activity_main.xml
```

## Build Commands

```bash
# Build the project
./gradlew build

# Build the library module
./gradlew :ElasticLayout:build

# Install the app on a connected device/emulator
./gradlew :app:installDebug

# Run tests
./gradlew test
./gradlew connectedAndroidTest
```

## Usage

### Dependency

```kotlin
dependencies {
    implementation("io.github.xesam:android-elastic:0.0.1")
}
```

### Basic Example

```xml
<io.github.xesam.android.elastic.ElasticLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content">

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="This text will compress when space is limited" />

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="[Important]" />
</io.github.xesam.android.elastic.ElasticLayout>
```

### Using XML Attributes

```xml
<io.github.xesam.android.elastic.ElasticLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content">

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        app:layout_elastic="true"
        android:text="Elastic content" />

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        app:layout_follower="true"
        android:text="Follower content" />
</io.github.xesam.android.elastic.ElasticLayout>
```

## How It Works

1. **First Pass**: Measures all children to determine their desired sizes
2. **Space Calculation**: Determines available width based on parent constraints
3. **Distribution**:
   - If follower is hidden: Elastic uses all available width
   - If space is sufficient: Both show at desired widths
   - If space is limited: Follower gets full width, Elastic gets remainder
4. **Second Pass**: Re-measures the elastic child with the exact calculated width

## Requirements

- Android SDK 21+ (Android 5.0 Lollipop)
- Kotlin 1.8+
- AndroidX Core KTX

## Publishing

- Group: `io.github.xesam`
- Artifact: `android-elastic`
- Version: `0.0.1`

## License

This project is licensed under the terms specified in the project configuration.
