# Blizu — Elderly & Caretaker Assistance

## Team
- Marko Mijoski - 231040
- Marija Misajlovska - 231113
- Aleksandar Milkov - 

Android app (Kotlin + Jetpack Compose + Material 3) for connecting elderly users with their caretakers and monitoring safe-zone location status.

## Current Functionalities
- **Authentication & Onboarding:** Email/Password sign-in & sign-up, Google Sign-In (Credential Manager), and role-based onboarding (`ELDERLY` or `CARETAKER`).
- **Home:** Role-aware dashboard showing linked caretakers (for Elderly) or linked elderly accounts (for Caretakers).
- **Location:** Live MapLibre map with safe-zone circle, location permissions handling, background safe-zone monitoring service, and status badge.
- **Profile & Linking:** User profile info, Sign Out, 6-character invite code generation (`ELDERLY`), invite code redemption (`CARETAKER`), and revoking/removing active links.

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
