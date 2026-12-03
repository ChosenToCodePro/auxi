# Auxiliary Privacy Policy

> **Publication checklist:** Replace every bracketed field before publishing this policy. The current app code has account sign-in and creation controls disabled for the student testing release, but includes account and synchronization code. If account creation is enabled for a release, implement both in-app and web-based account deletion before publishing.

**Effective date:** December 3, 2026  
**App:** Auxiliary  
**Published by:** [Publisher's legal name or developer name]  
**Privacy contact:** [Privacy contact email]  
**Account deletion requests:** [Public account-deletion request URL]

This policy explains how Auxiliary handles information when you use the app. It applies to the Auxiliary Android app and its account and synchronization features.

## Information Auxiliary handles

### Information stored on your device

Auxiliary stores app settings and gameplay information on your device. This may include theme and display preferences, onboarding status, local points and progress, and pending reward-synchronization records. If you enter a nickname or email for an account, the app may also store that information locally to display your profile and support account synchronization.

This information is stored in the app's private storage. Android backup or device-transfer settings may copy some app data, depending on your device and account settings.

### Information used by account features

Sign-in and account-creation controls are disabled in the current student testing release. Existing signed-in sessions may still connect to Auxiliary's account services.

When account features are available or used, Auxiliary and its service provider may handle:

- Your email address and account identifier, to authenticate your account.
- Your password, which is sent to the authentication provider for verification. Supabase documents that it stores password hashes rather than plaintext passwords.
- A nickname you choose.
- Account progress, including current and lifetime points, pull counts, and related game counters.
- Reward and refresh records needed to synchronize progress, such as reward amounts, event identifiers, rarity, slot, and whether a pull used points.

The app's current account services do not send your math expressions, entered answers, or wheel-by-wheel lesson activity to Auxiliary's backend.

Auxiliary does not request access to your contacts, camera, microphone, or precise location. The app uses audio playback for sound effects; it does not record audio. The Android app requests internet and network-state access to support account and synchronization features.

## How information is used

Auxiliary uses information to:

- Run lessons, save preferences and local progress, and remember onboarding completion.
- Authenticate accounts and retrieve or update account nicknames.
- Synchronize points and related game progress across account sessions.
- Retry a progress update if a network request fails.

The app does not use this information for targeted advertising.

## Service providers and sharing

Auxiliary uses **Supabase** for account authentication and cloud database functions. When account or synchronization features are used, relevant account and gameplay data is sent to Supabase over an HTTPS connection. Supabase processes that data to provide the service and may process technical information needed to operate and secure its infrastructure, such as connection and authentication logs. See [Supabase's Privacy Policy](https://supabase.com/privacy).

Auxiliary does not sell personal information. The current app code does not include advertising or analytics SDKs. Android, Google Play, and your device provider may independently process information under their own policies when you install or use the app, or when Android backup is enabled.

Service providers may process information in countries where they or their infrastructure operate.

## Children and student users

Auxiliary is an educational app for students and may be used by children. Core learning activities do not require an account. Please avoid putting a student's full name or other sensitive information in a nickname.

Parents and guardians may contact **[Privacy contact email]** to ask about a child's information or request its deletion. If account features are enabled for children, Auxiliary will handle those features in accordance with applicable consent requirements and platform policies.

## Retention and deletion

Local settings and progress remain on the device until they are cleared in Android settings or the app is uninstalled. Android backup or device-transfer settings may retain a copy.

Cloud account information is retained while the account remains active. To request deletion of an account and its associated cloud data, use **[Public account-deletion request URL]** or contact **[Privacy contact email]**. Requests will be verified and completed within **[state your actual processing timeframe]**, except where information must be retained for a specific legal or security reason. Backup copies and service logs may remain until they expire under the provider's configured retention schedule.

You may also contact us to request access to or correction of your information.

## Security

Auxiliary communicates with its Supabase service using HTTPS. Supabase Auth handles password storage; according to Supabase, passwords are stored as salted hashes rather than plaintext. Auxiliary stores local app data in Android app-private storage. No method of transmission or storage is completely secure, so we cannot guarantee absolute security.

## Changes to this policy

We may update this policy when the app or its data practices change. The effective date above will be updated when a new version is published. Material changes will also be communicated through the app or its store listing when appropriate.

## Contact

For privacy questions or requests, contact:

**[Publisher's legal name or developer name]**  
**Email:** [Privacy contact email]  
**Account deletion requests:** [Public account-deletion request URL]
