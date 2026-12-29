# Mushin

A calm mood diary for Android. Write or say how you feel, and the feelings appear as coloured drops whose size shows how strong they are.

- Everything stays on the phone: emotion hints come from a local dictionary and a small model that learns on the device. No accounts, no analytics.
- The app goes online only to look for a new version, to fetch new articles from this repository, and, if you choose it, to download the Whisper speech model once. If you choose Google for speech, Google's recognizer handles the sound.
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

Licence texts of everything the app ships are in `app/src/main/assets/licenses` and in the app under «Я → Лицензии».

Diagnosis titles and codes (`app/src/main/assets/dx.tsv`): ICD-11, © World Health Organization, [CC BY-ND 3.0 IGO](https://creativecommons.org/licenses/by-nd/3.0/igo/), with WHO's codes and URIs; ICD-10, © World Health Organization. Everyday names, Russian ICD-10 titles and some ICD-10/11 matches are additions by Mushin, not WHO data. WHO has not endorsed this app.

Speech recognition on the phone: [whisper.cpp](https://github.com/ggml-org/whisper.cpp) (MIT, vendored in `app/src/main/cpp/whisper.cpp`, CPU part only).
