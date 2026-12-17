# Mushin

A calm mood diary for Android. Write or say how you feel, and the feelings appear as coloured drops whose size shows how strong they are.

- Everything stays on the phone: emotion hints come from a local dictionary and a small model that learns on the device. No accounts, no analytics.
- The only network request is a check of `latest.json` on this repository's `releases` branch, so the app can offer an update.
- Russian and English interface.

## Install

Download the newest APK from the [releases branch](../../tree/releases). Later versions install over it from inside the app («Я → Обновления»).

## Build

```
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Kotlin, Jetpack Compose, Room, DataStore, WorkManager, [Haze](https://github.com/chrisbanes/haze).

## Credits

Diagnosis titles and codes (`app/src/main/assets/dx.tsv`) come from the WHO ICD-11 and ICD-10 tabulations and mapping tables, © World Health Organization, used under [CC BY-ND 3.0 IGO](https://creativecommons.org/licenses/by-nd/3.0/igo/). Russian ICD-10 titles follow the official Russian edition.
