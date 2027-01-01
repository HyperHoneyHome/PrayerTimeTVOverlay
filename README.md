# PrayerTime TV Overlay

Native Java Android TV overlay project targeting Android 8.0+ (tested target configuration: Android 10 / API 29). Designed for landscape Android TV boxes and D-pad navigation, including the X96Q family. No root access is required.

## Important source verification status

The official INM page is `https://www.meteo.tn/fr/heures-prieres`. Its publicly indexed page content exposes the five labels `AL SOBH`, `AL DHOHR`, `AL ASR`, `AL MAGHREB`, and `AL ICHA`. The live page's underlying API, exact HTML form behaviour, and all city option values could not be independently inspected in this build environment. Therefore this project uses a defensive HTML/form parser rather than claiming an undocumented API exists. It only saves a schedule when all five labels have recognizable explicit times. A changed or JavaScript-only page produces an error and preserves the previous cache; it never calculates or invents prayer times.

**Before relying on it for prayer observance:** run the live-source verification steps below on the target X96Q and compare the selected city and all five values against the official page. If the page is populated only after JavaScript/AJAX, the repository will need a WebView-based extraction adapter or a verified official endpoint; the current Jsoup adapter will report a parse failure rather than guess.

## Features

- `TYPE_APPLICATION_OVERLAY` window, non-focusable and non-touchable so the TV remote remains directed to the foreground app.
- Start/stop/show controls, boot auto-start preference, foreground service notification.
- City text selection, Arabic/English/French UI language setting, 12/24-hour format.
- Top-centre/left/right placement, opacity, width, height and text-size controls.
- Individual prayer visibility and next-prayer countdown toggle.
- Official-page fetch, complete-five-times validation, local JSON cache and offline fallback.
- Unique periodic WorkManager refresh (6/12/24 hours; actual execution is subject to Android scheduling constraints).
- TV launcher category, landscape activity, touchscreen not required.

## Build

1. Open this folder in Android Studio (recent version supporting Android Gradle Plugin 8.7.3).
2. Install Android SDK Platform 35 and Build Tools offered by Android Studio.
3. Let Gradle sync and download dependencies (`androidx.work:work-runtime:2.9.1`, `jsoup:1.18.3`).
4. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. The debug APK is normally at `app/build/outputs/apk/debug/app-debug.apk`.
6. For a release APK, use **Build > Generate Signed Bundle / APK > APK** and create a signing key. Keep the key private and backed up.

Command-line build (after installing Android SDK and Gradle):

```bash
gradle assembleDebug
```

## Install on the X96Q

- Transfer the APK to the box and install it using the device's normal package installer.
- Open PrayerTime TV Overlay and grant **Display over other apps** in Android settings.
- Enter the city exactly as displayed by the INM page, then press **Refresh prayer schedule now**.
- Check the reported city/date and compare each time with the official Meteo.tn page on the same device.
- Press **Start overlay**. Test D-pad navigation in another app and verify the overlay does not take focus.
- Enable boot startup only after manually confirming that the box permits overlay startup after reboot.

## Debugging / limitations

- **Refresh failed / no five times:** likely server markup, form submission, anti-bot response, or JavaScript rendering changed. Inspect the live response HTML and update `PrayerRepository`; do not replace this with guessed times.
- **City remains wrong:** the city selector/form may be JavaScript-driven or its city label differs from the entered text. The current adapter selects only an exact option match found in server HTML.
- **Overlay permission granted but not visible:** some TV firmwares restrict overlays or kill background services. Check Android's special app access and battery/background settings.
- **Overlay disappears after reboot:** OEM boot restrictions can prevent automatic startup. Open the app once after boot and start it manually.
- **WorkManager refresh is not an exact clock-time alarm:** Android batches periodic work to save power. It is a best-effort refresh interval, not a guarantee of a specific minute.
- **Android 13+ notifications:** newer firmware may separately require notification permission for the ongoing service notification.
- This project has not been built or executed on physical X96Q hardware in this environment. Device-specific verification remains outstanding.

## Project map

- `MainActivity.java` — TV-friendly settings and controls.
- `OverlayService.java` — floating, non-interactive overlay and countdown.
- `PrayerRepository.java` — official page retrieval, city form attempt, strict parser and cache.
- `RefreshWorker.java` — network-constrained background refresh.
- `BootReceiver.java` — boot startup and periodic work scheduling.
- `PrayerData.java` — validated schedule data model.

## Data safety

The app stores the most recent successful schedule and preferences locally in SharedPreferences. It does not upload location or user settings to a third-party server. Network access is used for the official INM website only.
