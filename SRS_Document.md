# Software Requirements Specification (SRS)
## Project: Blizu — Elderly & Caretaker Assistance

---

## 1. Introduction

### 1.1 Purpose
This Software Requirements Specification (SRS) document defines the functional and non-functional requirements for **Blizu**, an Android mobile application designed to connect elderly or dependent users with their family members or caretakers. It enables real-time location sharing, dynamic safe-zone (geofence) monitoring, local instant alerting, and care relationship management.

### 1.2 Scope
Blizu is developed natively for Android using Kotlin, Jetpack Compose, and Material 3, backed by Firebase (Authentication, Cloud Firestore) and MapLibre GL for maps.
The application serves two distinct user roles:
- **Elderly (Protected User):** Shares location data, views assigned circular safe zones, manages care links via invite codes, and controls location sharing state.
- **Caretaker (Monitoring User):** Monitors linked elderly users, sets and edits safe zones, receives real-time breach/sharing-off alerts, and manages multiple care relationships.

#### Out of Scope
To ensure clear project boundaries, the following features are explicitly **out of scope** for this release:
1. **Cross-Platform Support:** There is no iOS, desktop, or web client version; the app is strictly native Android (API 26+).
2. **Historical Route Playback:** The app tracks current and last-known live coordinates but does not store or render historical movement paths/timelines.
3. **Emergency SOS Telephony:** The app provides safe-zone breach notifications and status monitoring but does not execute direct automated emergency calls (e.g., dialing 112/911) or police dispatch integration.

### 1.3 Definitions, Acronyms, and Abbreviations
- **SRS:** Software Requirements Specification
- **UI / UX:** User Interface / User Experience
- **Firestore:** Firebase Cloud Firestore NoSQL Database
- **Safe Zone:** A circular geographical area defined by latitude, longitude, and radius (in meters).
- **Care Link:** An established relational connection between an Elderly user and a Caretaker.

### 1.4 References
- Project Repository: `mpip-locationTeam` (Blizu Location)
- Android Jetpack Compose & Material 3 Guidelines
- Firebase Cloud Firestore Documentation
- MapLibre GL Native Android Documentation

---

## 2. Overall Description

### 2.1 Product Perspective
Blizu operates on a client-server architecture where Android client devices communicate securely with Firebase backend services (Authentication and Cloud Firestore). Background tasks run via Android Foreground Services (`SafeZoneMonitorService`) to ensure reliable location evaluation and safe zone breach detection even when the app is minimized.

### 2.2 Product Functions
1. **Authentication & Role Onboarding:** Email/Password and Google Sign-In with Android Credential Manager; role selection (`ELDERLY` or `CARETAKER`).
2. **Role-Aware Dashboards:** Customized home screens reflecting the user's role and linked accounts.
3. **Real-Time Location Tracking & Sharing:**
   - Elderly users toggle location sharing on/off.
   - Foreground service publishes live GPS coordinates and sharing status to Firestore.
   - Caretakers monitor live locations of all linked elderly users.
4. **Dynamic Safe Zone Management:** Caretakers define, edit, and delete circular safe zones (center coordinate + radius 50m–2000m). Each Elderly user has **exactly one active safe zone**.
5. **Care Linking & Invite System:** Elderly users generate 6-character single-use expiring invite codes (valid for **24 hours**). Caretakers redeem codes to establish active links. The relationship model is **many-to-many** (a caretaker can monitor multiple elderly users, and an elderly user can be monitored by multiple caretakers).
6. **Account & Profile Management:** Profile updates, password changes, invite code sharing, link removal, and permanent account deletion with cascading cleanup.

### 2.3 User Classes and Characteristics
- **Elderly Users:** Individuals requiring safety oversight. Requires a simplified, accessible UI with prominent toggles.
- **Caretakers:** Family members or professional caregivers monitoring dependent users. Requires multi-user dropdown navigation and administrative safe-zone controls.

### 2.4 Operating Environment & Android Permissions
- **Platform:** Android OS (Minimum SDK 26, Target SDK 34+).
- **Runtime Permissions Required (API 26–34+):**
  - `ACCESS_FINE_LOCATION` & `ACCESS_COARSE_LOCATION`: Required for GPS positioning and safe zone distance calculation.
  - `ACCESS_BACKGROUND_LOCATION` (Android 10+ / API 29+): Required for continuous background monitoring and safe zone verification.
  - `POST_NOTIFICATIONS` (Android 13+ / API 33+): Required for displaying breach and status alerts.
  - `FOREGROUND_SERVICE_LOCATION` (Android 14+ / API 34+): Required to run location-type foreground services (`SafeZoneMonitorService`).

### 2.5 Design and Implementation Constraints
- **Battery Optimization:** Adaptive tracking policy (low-power network polling every 20 minutes while inside the safe zone; high-accuracy continuous GPS tracking every 15–30 seconds when outside the safe zone).
- **Offline Resilience:** Local caching (`SharedPreferences`) ensures offline app startup and state persistence.

---

## 3. System Architecture & UML Diagrams

### 3.1 Use Case Overview
```mermaid
graph TD
    subgraph Blizu System
        U[Elderly User] -->|Generate Invite Code| S1[Care Link System]
        U -->|Toggle Sharing| S2[Location Sharing]
        U -->|View Safe Zone| S3[Map & Geofencing]

        C[Caretaker User] -->|Redeem Invite Code| S1
        C -->|Monitor Live Location| S2
        C -->|Create / Edit Safe Zone| S3
        C -->|Receive Breach Alerts| S4[Notification System]
    end
```

### 3.2 Entity-Relationship (ER) / Firestore Schema Diagram
```mermaid
erDiagram
    USERS {
        string uid PK
        string email
        string fullName
        string role
        boolean onboardingCompleted
    }

    PAIR_INVITES {
        string code PK
        string elderlyUid FK
        string elderlyName
        timestamp expiresAt
        boolean used
    }

    CARE_LINKS {
        string linkId PK
        string elderlyUid FK
        string caretakerUid FK
        string status
        timestamp createdAt
    }

    SAFE_ZONES {
        string elderlyUid PK
        double latitude
        double longitude
        double radiusMeters
    }

    ELDERLY_LOCATIONS {
        string elderlyUid PK
        double latitude
        double longitude
        timestamp timestamp
        boolean isSharing
    }

    USERS ||--o{ PAIR_INVITES : "generates"
    USERS ||--o{ CARE_LINKS : "participates in"
    USERS ||--|| SAFE_ZONES : "defines 1 zone"
    USERS ||--|| ELDERLY_LOCATIONS : "publishes live pos"
```

---

## 4. System Features & Functional Requirements

### 4.1 Authentication & Onboarding
- **FR-AUTH-01:** The system shall allow users to sign up and sign in using Email and Password.
- **FR-AUTH-02:** The system shall support Google Sign-In via Android Credential Manager.
- **FR-AUTH-03:** During registration, users must select their role (`ELDERLY` or `CARETAKER`).

### 4.2 Location Tracking & Sharing
- **FR-LOC-01:** The **Elderly** interface shall provide a prominent toggle for Location Sharing ("Sharing with `<name>`" vs. "Sharing off").
- **FR-LOC-02:** When enabled, `SafeZoneMonitorService` shall run as a foreground service, capturing location updates and publishing them to `elderly_locations/{uid}`.
- **FR-LOC-03:** **Caretakers** shall have read access to linked elderly location feeds without sharing their own location.

### 4.3 Dynamic Safe Zones & Geofencing
- **FR-ZONE-01:** Each **Elderly** user shall have **exactly one** safe zone stored at `safe_zones/{elderlyUid}`. **Caretakers** of that elderly user shall be able to view, create, edit, and delete this safe zone.
- **FR-ZONE-02:** A safe zone shall consist of a center coordinate and a radius between 50 meters and 2,000 meters.
- **FR-ZONE-03:** The background service shall compute the distance between the elderly user's current GPS location and the safe zone center.
- **FR-ZONE-04:** If an elderly user exits the safe zone boundaries, the system shall detect the breach and generate a local notification **within 5 to 10 seconds** of the location fix.

### 4.4 Care Linking & Invite System
- **FR-LINK-01:** An **Elderly** user shall be able to generate a 6-character invite code (`pair_invites`) that expires automatically after **24 hours** and is **single-use** (marked `used = true` upon redemption).
- **FR-LINK-02:** A **Caretaker** shall input the 6-character code to redeem it and establish an active care link (`care_links/{elderlyUid}_{caretakerUid}`). The relationship is **many-to-many**.

### 4.5 Notifications & Alerting
- **FR-NOTIF-01:** `SafeZoneNotifier` shall generate local system notifications (using high-importance notification channels) within **5 to 10 seconds** when an elderly user breaches a safe zone or turns off location sharing.

---

## 5. Non-Functional Requirements (NFR)

### 5.1 Performance & Timing
- **NFR-PERF-01 (Tracking Intervals):** Location tracking shall adapt dynamically based on proximity to the safe zone:
  - *Inside Safe Zone (Idle / Low Power):* Location updates and checks occur every **20 minutes**, preferring the network provider to conserve battery.
  - *Outside Safe Zone (Active Tracking):* High-accuracy GPS/network tracking operates continuously, updating location and evaluating distance every **15 to 30 seconds**.
- **NFR-PERF-02 (Alert Latency):** Local notifications for safe zone exits or sharing toggle changes must be generated and displayed within **5 to 10 seconds** of detection.
- **NFR-PERF-03 (UI Frame Rate):** Jetpack Compose UIs must maintain a steady **60 FPS** during map interactions and list rendering.

### 5.2 Security & Privacy
- **NFR-SEC-01:** Client-server communication with Firebase must be encrypted via HTTPS/TLS.
- **NFR-SEC-02:** Firestore Security Rules must enforce that only active linked caretakers can read elderly locations, and only elderly users can modify their profile and location sharing state.

### 5.3 Reliability & Availability
- **NFR-REL-01:** Background foreground services must be robustly structured to handle OS lifecycle changes and retain state using local SharedPreferences caching.
