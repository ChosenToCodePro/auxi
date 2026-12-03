# Auxiliary

Auxiliary is an Android math-learning app built around interactive number wheels. Students work with arithmetic expressions, compare them with target values, and explore how changing operands changes an answer.

> **Release:** AUX_RC 0.8 (`versionCode` 6)

## Features

- Interactive number wheels and answer coercion that reflect operand changes in the answer display.
- Practice screens for arithmetic, percentages, exponents, averages, and multi-step target-number problems.
- Answer-state feedback for valid, invalid, trivial, and near-correct answers.
- A paged activity deck, points, and randomized activity refreshes.
- Material Design and RubyDung visual themes, with theme-specific backgrounds, number styling, and sound effects.
- Adaptive layouts, accessibility settings, and controls for pager locking, review, and motion.
- Local settings and progress, with optional account-based progress and nickname synchronization.

## Project structure

```text
app/src/main/java/com/shine/auxi/
├── algorithms/   Problem generation, assessment sessions, and points
├── onboard/      Onboarding and tutorials
├── remote/       Supabase authentication and synchronization
├── screens/      Math activities and assessment screens
├── settings/     App settings and local persistence
├── skins/        Material Design and RubyDung themes
└── vertarc/      Pager, navigation, and profile UI
```

The privacy policy draft is in [PRIVACY_POLICY.md](PRIVACY_POLICY.md). Replace its bracketed publisher, contact, retention, and account-deletion details before publishing it. The policy should be hosted as a public webpage and linked from the app and Google Play listing.

## Build

Open the project in a compatible version of Android Studio, or build from a shell with the Gradle wrapper:

```bash
./gradlew assembleDebug
```

The project uses Kotlin, Jetpack Compose, Gradle, and Android Gradle Plugin. It currently targets Android API 37 and supports Android API 29 and newer. Install the required Android SDK platform and a compatible JDK through Android Studio. You can also import the project by selecting this repository's root directory.

## Account and backend setup

Account authentication and cloud synchronization use Supabase. The client configuration is in `app/src/main/java/com/shine/auxi/remote/Connect.kt`; backend functions and progress models are in the `remote/` package. A working backend needs the matching authentication configuration, database functions, access policies, and nickname/progress storage expected by the app.

The app currently includes a Supabase URL and publishable client key in its source configuration. Do not put a Supabase service-role key or other privileged secret in the Android app or commit one to this repository. Treat database access policies and server-side functions as the security boundary for client requests.

Sign-in and account-creation controls are temporarily disabled in the student testing release. If account creation is enabled for a release, provide an in-app account-deletion option and a public web page for deletion requests, and update the privacy policy and Play Console Data safety declarations to match the release's actual behavior.

## Privacy and data handling

Auxiliary stores preferences and some progress locally. When an authenticated account is used, it can synchronize an email-based account, nickname, points, and related game progress through Supabase. The current implementation does not send lesson expressions or entered answers to the backend. See [PRIVACY_POLICY.md](PRIVACY_POLICY.md) for the current draft and remaining publication details.

## Contributing

Contributions should preserve the separation between math evaluation and UI presentation, and should keep theme-specific rendering inside the skin system where practical. Before submitting a change, describe the behavior it changes and the devices or screen sizes you considered. Do not commit signing credentials, privileged backend keys, user data, or generated release bundles.

## License

No license file is currently included. Unless a license is added, reuse, modification, and redistribution are not granted by this repository.
