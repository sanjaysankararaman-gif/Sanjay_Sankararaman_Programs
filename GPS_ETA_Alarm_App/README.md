# Alarm on Arrive

Alarm on Arrive is an Android app for reminders tied to a destination. Set a place on the map and choose whether to be alerted as you approach it or when you arrive. For approach reminders, the app can check route travel time and schedule an alert before the estimated arrival.

## Features

- Create, edit, enable, disable, and delete destination reminders.
- Search for places with Mapbox and choose a destination on the TomTom map. TomTom also provides traffic-aware ETA routing.
- Set an arrival radius or request an alert a chosen number of minutes before arrival.
- Choose an automatic, driving, cycling, or walking route mode for ETA reminders. Automatic mode uses current GPS speed, and route checks refresh from the latest location with TomTom's live traffic-aware routing.
- Repeat a reminder on selected days, or set it to run once.
- Add an optional note to an alarm.
- Snooze or dismiss a ringing alarm. Dismissing a one-time reminder disables it.
- Choose a ringtone and set the app's alarm volume.
- Switch between light and dark themes.
- Use location geofences for arrival reminders and adaptive ETA checks for approach reminders.

## Requirements

- Android Studio with a JDK 17 toolchain.
- Android SDK platform 37.
- A Mapbox public access token for place search.
- A TomTom API key with Map Display, Search, and Routing enabled.

## Set up

1. Clone the repository and open it in Android Studio.
2. Create a `local.properties` file in the project root (this file is ignored by Git) and add your provider tokens:

   ```properties
   MAPBOX_ACCESS_TOKEN=your_mapbox_public_token
   TOMTOM_API_KEY=your_tomtom_routing_key
   ```

3. Sync Gradle, select the `app` run configuration, and run it on a device or emulator. Location and notification permissions are needed for the corresponding reminder features.

The app reads both tokens from `local.properties` and includes them in the installed app. Mobile app tokens can be extracted, so use a public Mapbox token with only search access and monitor usage. Restrict the TomTom key to Map Display, Search, and Routing. Never commit real tokens or paste them into source code, issues, or screenshots. Rotate any exposed token in its provider dashboard.

Mapbox Search Box suggestions use a session token; address autocomplete is also requested as a fallback. When a user selects a suggestion, TomTom Search resolves the saved coordinates so the reminder and map use TomTom location data. Search Box coverage is limited by Mapbox's supported regions.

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
- Mapbox Search Box and Geocoding APIs for place suggestions
- TomTom Map Display and Routing APIs for map tiles and traffic-aware ETA checks

## Privacy

Reminders are stored locally on the device. Place search uses Mapbox; map tiles and route-time requests use TomTom. Location access supports current-location map setup and arrival geofences. Review the privacy policy draft and replace its placeholders with the publisher's actual contact and data-handling details before distribution.

## License

No license has been specified yet. All rights reserved unless a license is added to this repository.
