# Alarm on Arrive

Alarm on Arrive is an Android app for reminders tied to a destination. Set a place on the map and choose whether to be alerted as you approach it or when you arrive. For approach reminders, the app can check route travel time and schedule an alert before the estimated arrival.

## Features

- Create, edit, enable, disable, and delete destination reminders.
- Search for places and choose a destination by moving the map pin. The map and place search use TomTom.
- Set an arrival radius or request an alert a chosen number of minutes before arrival.
- Repeat a reminder on selected days, or set it to run once.
- Add an optional note to an alarm.
- Snooze or dismiss a ringing alarm. Dismissing a one-time reminder disables it.
- Choose a ringtone and set the app's alarm volume.
- Switch between light and dark themes.
- Use location geofences for arrival reminders and adaptive ETA checks for approach reminders.

## Requirements

- Android Studio with a JDK 17 toolchain.
- Android SDK platform 37.
- A TomTom API key with the required Search, Map Display, and Routing products enabled.

## Set up

1. Clone the repository and open it in Android Studio.
2. Create a `local.properties` file in the project root (this file is ignored by Git) and add your TomTom key:

   ```properties
   TOMTOM_API_KEY=your_tomtom_api_key
   ```

3. Sync Gradle, select the `app` run configuration, and run it on a device or emulator. Location and notification permissions are needed for the corresponding reminder features.

The app reads the key in `app/build.gradle.kts` and includes it in the installed app. A mobile app cannot keep a client API key secret; restrict the key to only the TomTom products and usage the app needs, set usage limits where available, and monitor it. Never commit a real key, paste one into source code, or include one in an issue or screenshot. If a key has been exposed, rotate it in TomTom's developer portal.

## Build

```bash
./gradlew :app:assembleDebug
```

For a Play release, configure an upload keystore and provide these environment variables to Gradle:

```text
ALARM_UPLOAD_STORE_FILE
ALARM_UPLOAD_STORE_PASSWORD
ALARM_UPLOAD_KEY_ALIAS
ALARM_UPLOAD_KEY_PASSWORD
```

The release build is unsigned unless all four values are set. Keep the keystore and passwords outside the repository. Play publishing also requires a permanent application ID, finalized store listing, hosted privacy policy, and completed Play Console declarations. See [docs/PLAY_STORE_RELEASE.md](docs/PLAY_STORE_RELEASE.md) and the [privacy policy draft](docs/PRIVACY_POLICY_DRAFT.md).

## Technology

- Kotlin and Jetpack Compose with Material 3
- Room for local reminder storage
- WorkManager and AlarmManager for ETA and alarm scheduling
- Google Play services location and geofencing
- TomTom Search, Map Display tiles, and Routing APIs

## Privacy

Reminders are stored locally on the device. Place search and routing requests send the query or route coordinates to TomTom. Location access supports current-location map setup and arrival geofences. Review the privacy policy draft and replace its placeholders with the publisher's actual contact and data-handling details before distribution.

## License

No license has been specified yet. All rights reserved unless a license is added to this repository.
