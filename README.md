# Blizu — Elderly & Caretaker Assistance

## Team
- Marko Mijoski - 231040
- Marija Misajlovska - 231113
- Aleksandar Milkov - 231066

Android app (Kotlin + Jetpack Compose + Material 3) for connecting elderly users with their caretakers and monitoring safe-zone location status.

## Current Functionalities
- **Authentication & Onboarding:** Email/Password sign-in & sign-up, Google Sign-In (Credential Manager), and role-based onboarding (`ELDERLY` or `CARETAKER`).
- **Home:** Role-aware dashboard showing linked caretakers (for Elderly) or linked elderly accounts (for Caretakers).
- **Location & Dynamic Safe Zones:**
  - **Elderly:** View-only circular safe zone on a MapLibre map, single **Location Sharing** toggle (`"Sharing with <name>"` / `"Sharing off"`), offline local caching (`SharedPreferences`) with one-time startup sync and realtime Firestore updates, and background monitoring that skips alerts when no safe zone is set.
  - **Caretaker:** Never shares their own location. Monitors all linked elderly users in realtime (`elderly_locations`), fires alerts when any linked elderly user leaves their safe zone or turns sharing off, shows a dropdown with attention indicators when linked to multiple elderly users, and lets caretakers tap the map to set the center, adjust radius (`50 m` – `2000 m`), save, or delete the shared safe zone (displaying who last edited it).
- **Profile & Account Management:**
  - Edit profile (full name, phone number, and preferred name for Elderly) with validation.
  - Change password for Email/Password accounts (hidden for Google accounts).
  - 6-character invite code generation (`ELDERLY`), invite code redemption (`CARETAKER`), and removing active links with confirmation.
  - Sign out (with confirmation, stopping background location tracking) and permanent account deletion (requires typing `DELETE`, cleans up auth account, profile, links, invite codes, elderly safe zone & location data, and local cache; deleting a caretaker preserves elderly safe zones).

## Firebase Setup (For Colleagues)
1. **Create / Open Firebase Project:** Go to the [Firebase Console](https://console.firebase.google.com/) and open or create the project.
2. **Register Android App:**
   - Package name: `com.example.mpip_locationteam`
   - Add your debug SHA-1 fingerprint (required for Google Sign-In). You can get it by running `.\gradlew.bat signingReport`.
3. **Add `google-services.json`:**
   - Download `google-services.json` from Project Settings and place it in `app/google-services.json` (do not commit secrets if the repo is public).
4. **Enable Authentication Providers:**
   - In **Build -> Authentication -> Sign-in method**, enable **Email/Password** and **Google**.
5. **Enable Cloud Firestore & Deploy Rules:**
   - In **Build -> Firestore Database**, create the database.
   - Copy the contents of `firestore.rules` from the project root into **Firestore -> Rules** and publish them.
6. **Build & Run:**
   - Sync Gradle and run `.\gradlew.bat assembleDebug` (the `google-services` plugin is automatically applied once `app/google-services.json` is present).
   - Run unit tests with `.\gradlew.bat testDebugUnitTest`.

## Firestore Collections
- `users/{uid}` — User profile, role (`ELDERLY` / `CARETAKER`), and onboarding state.
- `pair_invites/{code}` — 6-character expiring invite codes created by Elderly users.
- `care_links/{elderlyUid}_{caretakerUid}` — Active/revoked links between Elderly and Caretaker accounts.
- `safe_zones/{elderlyUid}` — Shared circular safe zone per Elderly user (editable only by linked `ACTIVE` caretakers).
- `elderly_locations/{elderlyUid}` — Live/last-known coordinates and `isSharing` flag published by the Elderly device.
