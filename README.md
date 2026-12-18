# Verse Planner

An Android app that assigns consecutive Book of Mormon verses to readers based on locale-aware word count. The interface is in English; scripture text is fetched in the selected language.

## Build and run locally

1. Install Android Studio with Android SDK Platform 37 and JDK 17.
2. Open this folder in Android Studio and allow Gradle sync to finish.
3. Run the `app` configuration on an emulator or connect an Android phone with USB debugging enabled and select it as the target.
4. Run local unit tests with `./gradlew test`. For a connected phone, run `./gradlew connectedAndroidTest` to exercise Android ICU word segmentation.

The first launch needs internet access to load the Church's Book of Mormon language catalog. Chapter pages are fetched as needed and cached in the app's private cache directory for offline reuse. Language names and scripture text come from Church of Jesus Christ scripture pages; this project is independent and is not affiliated with or endorsed by the Church.

## Using the app

- Save common readers in order from least experienced to most experienced.
- Choose the readers for a session, add guests, and reorder the session list if needed.
- Select a language and enter a starting reference such as `Alma 32:28`.
- The app assigns one consecutive verse per reader. It counts words with the selected locale's word boundaries, gives shorter verses to less experienced readers, and preserves scripture order for ties.
- Open any assigned verse with its Gospel Library Online URL. Android can route the Church link to Gospel Library when installed and configured.

Video-only editions (including American Sign Language) appear as unavailable because they do not provide text for word counting. Partial text editions are accepted when the requested passage exists. The Church page layout can change, so verify the parser against live pages when Gospel Library Online changes.

## AI Usage Disclaimer

This repository was fully developed by Codex under guidance from me. 
