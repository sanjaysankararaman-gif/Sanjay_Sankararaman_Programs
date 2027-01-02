# Alarm on Arrive — Play Store release checklist

## Project release settings

- Current Android application ID is `com.example.etaalarm`. Replace it with the publisher's permanent reverse-domain ID before creating the Play Console app. Google Play does not let you change an app's application ID after publication.
- Current version is `1.0.0` / version code `1`. Increment the version code for every uploaded release.
- Build an Android App Bundle (`.aab`) for Play and configure Play App Signing with a separate upload key. The release build reads `ALARM_UPLOAD_STORE_FILE`, `ALARM_UPLOAD_STORE_PASSWORD`, `ALARM_UPLOAD_KEY_ALIAS`, and `ALARM_UPLOAD_KEY_PASSWORD` from the build environment. Do not commit the upload keystore or passwords. Without all four variables, Gradle produces an unsigned bundle that cannot be uploaded.
- Add the Mapbox public access token and TomTom API key through ignored `local.properties`. Both client tokens are bundled in the APK, so restrict Mapbox to Search and TomTom to Map Display, Search, and Routing, and monitor usage. Never put tokens in screenshots, issue reports, or source control.
- Search Box suggestions are limited to Mapbox's documented supported regions. Selected place text is resolved by TomTom Search before the coordinates are saved with the reminder.
- Run release builds and device checks on supported Android versions after the application ID, signing, key restrictions, and production policy disclosures are set.

## Play Console declarations and store assets

- Complete the Data safety form and publish a privacy policy at a stable public URL. The app stores reminder details on-device, sends place queries to Mapbox, and requests map tiles and route estimates from TomTom. Google Play Services processes device location for current-location selection, ETA checks, and geofencing. Confirm this inventory against the final build before submitting.
- Explain background location in the app before requesting it, and complete Google's background-location declaration with a demonstration video. Keep background location limited to arrival reminders and ETA checks.
- Declare `USE_EXACT_ALARM` and `USE_FULL_SCREEN_INTENT` in Play Console. The app's alarm behavior is its central function, but Google reviews these restricted capabilities.
- Complete content rating, target audience, ads (none, if that remains true), app access, and Data safety sections.
- Prepare a 512 × 512 store icon, feature graphic, phone screenshots, short description, full description, and support contact. The adaptive launcher vector is not the 512 × 512 Play listing asset.

## Product verification before submission

- Fresh install: location denied, approximate-only location, precise location, notification permission denied/granted, and background permission denied/granted.
- Arrival geofence: enter/exit, reboot restoration, disabled reminder, repeat-day behavior, Once behavior after dismissal, and deletion while registered.
- ETA: no network, TomTom key rejected, valid route response, adaptive recheck timing, and stale/estimated ETA display.
- Alarm: foreground and locked-screen presentation, snooze, dismiss, once auto-disable after dismiss, note visibility, volume setting, and light/dark theme.
- Accessibility and layout: TalkBack labels, large font, narrow screen, dark theme, and Android 14+ full-screen intent denial/fallback.

## Remaining publisher inputs

The publisher must choose the permanent application ID and public privacy-policy/support URLs. Store identity, legal contact details, screenshots, feature graphic, and signing credentials must come from the publisher; they are not inferred by this project.
