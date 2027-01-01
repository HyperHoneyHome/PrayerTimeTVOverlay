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

## Data safety

The app stores the most recent successful schedule and preferences locally in SharedPreferences. It does not upload location or user settings to a third-party server. Network access is used for the official INM website only.
