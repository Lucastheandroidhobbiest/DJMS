# DJ-MS System Architecture & Engineering Guide

Welcome to the **DJ-MS** developer documentation. This document provides a detailed architectural overview of the system, subsystem components, data flows, and design patterns for software engineers, code reviewers, and maintainers.

---

## 1. Executive Summary & Core Concept

**DJ-MS** is an intelligent, automated live event DJ master controller and presentation system built for Android. It transforms a primary Android phone into an event control hub and pairs seamlessly with an Android tablet or secondary display operating as a live **Billboard Presentation Display**.

### Core Capabilities
* **Dual-Device Master & Presentation Architecture:** A primary phone acts as the master controller while a secondary tablet/screen runs a live slideshow billboard synced over local Wi-Fi / Hotspot WebSockets.
* **Conversational SMS Guest Request Engine:** Intercepts incoming guest text messages in real time, normalizing and parsing commands in both Danish and English with support for polite question wrappers (*"Can you play..."*, *"Må jeg ønske..."*), multi-suffix cleaning (*"please"*, *"tak gerne"*), and interrogative question isolation.
* **Automated Guest Permitting & Onboarding:** As soon as the host permits a phone number (manually or via recent SMS approval), the system immediately dispatches a welcome text with clear instructions on requesting songs, speaking on the mic, or sending shoutouts.
* **Pre-Party & Dinner Hour Handling:** Song wishes received prior to party start or during dinner hour are queued silently as early requests. Guests receive confirmation that their track is saved and will play when the scheduled party starts or when the host immediately overrides. When party time starts or the host overrides, notification SMS messages are automatically sent.
* **Audio Ducking & Multi-Lingual Speech Synthesis:** Text-To-Speech (TTS) announcements in Danish and English for queued tracks, crowd callouts, live speech intros/outros, and shoutouts with automatic system audio ducking.
* **Spotify Integration:** Spotify Web API integration with OAuth2 PKCE auth, hybrid queue management, track searches, manual reordering, and playback controls.

---

## 2. High-Level Architecture Diagram

```
 +-----------------------------------------------------------------------+
 |                         HOST PHONE (Master)                           |
 |                                                                       |
 |   +--------------------+     +-------------------+     +----------+   |
 |   | SmsBroadcastReceiver| --> | GuestRequestMgr   | --> | Clarif.  |   |
 |   +--------------------+     +-------------------+     | Dialog   |   |
 |                                                        | Manager  |   |
 |   +--------------------+     +-------------------+     +----+-----+   |
 |   | HostPrefRepo       | --> | DjPartyViewModel  | <--------+       |
 |   | (Proto DataStore)  |     +---------+---------+                  |
 |   +--------------------+               |                            |
 |                                        v                            |
 |   +--------------------+     +-------------------+     +----------+   |
 |   | SpotifyAuthManager | --> | SpotifyQueueMgr   | --> | Audio    |   |
 |   | & WebApiClient     |     +-------------------+     | Ducking/ |   |
 |   +--------------------+                               | TTS      |   |
 |                                                        +----------+   |
 |   +---------------------------------------------------------------+   |
 |   | BillboardHostServer (Ktor HTTP/WebSocket Server)              |   |
 |   +--------------------------------+------------------------------+   |
 +------------------------------------|----------------------------------+
                                      | Local Wi-Fi / Hotspot WebSocket Sync
                                      v
 +-----------------------------------------------------------------------+
 |                     BILLBOARD TABLET (Display)                        |
 |                                                                       |
 |   +---------------------------------------------------------------+   |
 |   | BillboardClientManager (WebSocket Client)                     |   |
 |   +--------------------------------+------------------------------+   |
 |                                    v                                  |
 |   +---------------------------------------------------------------+   |
 |   | BillboardScreen (Slideshow: Now Playing, Top 3 Up Next, Menu, |   |
 |   |                   Schedule, Bar Items, Walk-Up Wishes)        |   |
 |   +---------------------------------------------------------------+   |
 +-----------------------------------------------------------------------+
```

---

## 3. Subsystem Breakdown & Key Components

### 3.1. SMS & Natural Language Request Engine
* **Source Files:**
  * `app/src/main/java/com/example/dj_ms/sms/SmsBroadcastReceiver.kt`
  * `app/src/main/java/com/example/dj_ms/sms/GuestRequestManager.kt`
  * `app/src/main/java/com/example/dj_ms/sms/ContactNameResolver.kt`

#### Key Responsibilities:
1. **SMS Interception:** `SmsBroadcastReceiver` captures incoming `android.provider.Telephony.SMS_RECEIVED` intents and routes them to `DjPartyViewModel`.
2. **Language Detection (`detectLanguage`):** Analyzes text for Danish characters (`æ`, `ø`, `å`) and vocabulary hint words (`DANISH_HINT_WORDS` vs. `ENGLISH_HINT_WORDS`) to automatically assign guest language (`DANISH` or `ENGLISH`).
3. **Conversational Prefix & Suffix Processing (`cleanPolitePayload`):** Matches conversational question wrappers (`POLITE_QUESTION_PREFIXES`: *"can you play "*, *"må jeg ønske "*, *"hvad med "*). Strips polite suffixes (`POLITE_QUESTION_SUFFIXES`: `" please"`, `" tak"`, `" gerne"`) in an iterative `while` loop to safely handle multi-suffix payloads.
4. **Command Routing:** Classifies commands into `GuestCommandType`:
   * `SONG_REQUEST`: Direct track requests.
   * `SHOUTOUT`: Announcements to be read aloud by TTS.
   * `SPEAK` & `DONE_SPEAKING`: Requests to duck music while a guest talks on the mic.
   * `QUEUE_STATUS`: Inquiries about what is currently playing and up next.
   * `HELP`, `YES`, `NO`, `UNCLEAR`, `PERSONAL_MESSAGE`.
5. **Interrogative Question Isolation:** Isolates questions containing interrogative words (`QUESTION_WORDS`: *where*, *what*, *when*, *why*, *how*, *hvad*, *hvor*, *hvornår*) that mention DJ terms (*"Where is the DJ?"*, *"What song is playing?"*). Routes them to `PERSONAL_MESSAGE` for host reply advisories rather than executing invalid track searches.

---

### 3.2. State Machine & Clarification Manager
* **Source File:** `app/src/main/java/com/example/dj_ms/manager/ClarificationDialogManager.kt`

#### Key Responsibilities:
1. **Interactive Clarification States:** Manages per-phone confirmation states (`pendingStates`):
   * `AwaitingSongConfirmation`: Interactive confirmation prompt when Spotify search yields `NeedsConfirmation`.
   * `AwaitingRetrySongConfirm`, `AwaitingSongTitle`, `AwaitingIntentSong`, `AwaitingIntentSpeak`, `AwaitingIntentShoutout`, `AwaitingShoutoutMessage`.
2. **Pre-Party & Dinner Hour Early Requests (`isPrePartyOrDinner == true`):**
   * Pre-party song requests bypass interactive SMS confirmation prompts and are stored as `EarlySongRequest` objects.
   * Returns SMS confirmation explicitly promising that the song will be played when the scheduled party begins, or if the host immediately overrides.
3. **Party Start & Host Override SMS Notifications:**
   * `flushEarlyRequestsIntoLiveQueue`: When the scheduled party starts, flushes early requests into the live queue and dispatches SMS notifications to requesters.
   * `overrideEarlyRequest`: Allows the host to immediately override an early request prior to party start, starting playback immediately and notifying the guest via SMS.
4. **Party Recap Generation (`buildPartyRecap`):** Aggregates party stats, total wish counts, unique guest counts, top requesters, requested tracks history, shoutout history, and mic speaker history.

---

### 3.3. Real-Time Host & Billboard Synchronization
* **Source Files:**
  * `app/src/main/java/com/example/dj_ms/sync/BillboardHostServer.kt`
  * `app/src/main/java/com/example/dj_ms/sync/BillboardClientManager.kt`
  * `app/src/main/java/com/example/dj_ms/sync/BillboardSyncModels.kt`

#### Key Responsibilities:
* **Local Offline Sync:** Operates without requiring an active internet connection by using local Wi-Fi or phone Wi-Fi Hotspot networks.
* **WebSocket State Broadcasts:** `BillboardHostServer` (Ktor WebServer on phone) broadcasts `BillboardStateSnapshot` JSON payloads on state changes (Now Playing track, Top 3 Up Next, schedule, menu items, bar items, attention alerts, drink toasts, active speaker).
* **Billboard Companion Client:** `BillboardClientManager` on the tablet connects to the server IP and updates UI state in real time with automatic reconnect capabilities.

---

### 3.4. Audio Ducking & Multi-Lingual Speech Synthesis
* **Source Files:**
  * `app/src/main/java/com/example/dj_ms/audio/DjVoiceSpeaker.kt` & `DjTtsManager.kt`
  * `app/src/main/java/com/example/dj_ms/audio/AudioFader.kt` & `AudioDuckingManager.kt`

#### Key Responsibilities:
* **TTS Speech Engine (`DjTtsManager`):** Wraps Android's `TextToSpeech` engine, selecting appropriate Danish or English voices.
* **Audio Ducking (`AudioDuckingManager`):** Requests system audio focus using `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`. Smoothly fades Spotify music volume down during TTS announcements (`DUCK_REASON_ANNOUNCEMENT`) or live guest speeches (`DUCK_REASON_GUEST_SPEECH`) and restores full volume when finished.

---

### 3.5. Spotify Integration & Queue Management
* **Source Files:**
  * `app/src/main/java/com/example/dj_ms/spotify/SpotifyAuthManager.kt`
  * `app/src/main/java/com/example/dj_ms/spotify/SpotifyWebApiClient.kt`
  * `app/src/main/java/com/example/dj_ms/spotify/SpotifyQueueManager.kt`

#### Key Responsibilities:
* **OAuth2 PKCE Authentication:** Handles secure browser auth flow and refresh token persistence in DataStore.
* **Spotify Web API Client:** Ktor HTTP client managing track searches, queueing (`/v1/me/player/queue`), playback state (`/v1/me/player`), volume adjustments, and track seeking.
* **Hybrid Queue Manager:** Maintains the active track list, history, track reordering, and immediate playback overrides.

---

### 3.6. Guest Permissions & Guest List Workflow
* **Source Files:**
  * `app/src/main/java/com/example/dj_ms/model/HostSettings.kt`
  * `app/src/main/java/com/example/dj_ms/data/HostPreferencesRepository.kt`
  * `app/src/main/java/com/example/dj_ms/ui/screen/GuestListScreen.kt`

#### Key Responsibilities:
* **Guest List Persistence:** Stores approved numbers/names in `HostSettings.confirmedGuests`.
* **Guest List Management UI (`GuestListScreen`):** Displays confirmed guests, recent incoming SMS senders, and a manual phone number input card (**"Permit new phone number / guest"**).
* **Automated Welcome SMS (`guestApprovalSmsMessage`):** When a host permits a number (via approval button or manual input), an SMS text is dispatched immediately containing a warm greeting and clear instructions on how to request songs (`SPIL [sang]`), speak on the mic (`TAL`), or send shoutouts (`HILSEN [besked]`).

---

### 3.7. User Interface Screens
* **`DeviceSetupWizardScreen.kt`:** Step-by-step setup guide for Bluetooth, Wi-Fi/Hotspot, AUX connections, and Billboard pairing.
* **`HomeScreen.kt`:** Primary host dashboard featuring playback controls, Standby mode, Early Requests banner with **"Play Now (Host Override)"** buttons, Now Playing card, Up Next queue, and mic controls.
* **`HostDashboardScreen.kt`:** Comprehensive configuration for party schedule, dinner hour, soundtracks, billboard toggles, menu items, scheduled speeches, and bar items.
* **`BillboardScreen.kt`:** Presentation display for tablets showing slideshow slides (Now Playing, Top 3 Up Next, Menu, Schedule, Bar Items, Walk-Up Wish dialog).
* **`DjMixDeckScreen.kt`:** Interactive DJ deck with volume fader, crowd drop button (*"HEY!"*), and queue reordering.
* **`PartyRecapScreen.kt`:** End-of-party summary displaying stats, total wishes, top requesters, requested track history, and shoutouts.

---

## 4. Key Data Flows

### Data Flow 1: Incoming Guest SMS Request
```
[Guest SMS] -> Android System
  -> SmsBroadcastReceiver
    -> DjPartyViewModel.onSmsReceived()
      -> GuestRequestManager.parseMessage()
        -> ClarificationDialogManager.processIncomingMessage()
          -> SpotifyQueueManager.searchTrack() / enqueueTrack()
          -> AudioDuckingManager & DjTtsManager (Announce song)
          -> Send SMS reply to Guest
```

### Data Flow 2: Permitting New Phone Numbers
```
[Host on GuestListScreen] -> Tap Approve or Type Phone Number
  -> HostSettings.confirmedGuests updated in DataStore
  -> DjPartyViewModel.sendSmsReplySafely()
  -> Guest receives Welcome & Instruction SMS
```

### Data Flow 3: Early Pre-Party Wishes & Host Override
```
[Guest texts wish before party start]
  -> Stored in ClarificationDialogManager._earlyRequests
  -> SMS reply sent: "Saved for when party starts or host overrides"
  
[Scenario A: Party Starts]
  -> DjPartyViewModel.startParty()
    -> ClarificationDialogManager.flushEarlyRequestsIntoLiveQueue()
      -> Queued to Spotify + SMS notification sent to guests

[Scenario B: Host Immediate Override]
  -> Host taps "Play Now (Host Override)" on HomeScreen
    -> DjPartyViewModel.overrideEarlyRequest()
      -> Played immediately on Spotify + SMS notification sent to guest
```

### Data Flow 4: Real-Time Phone to Billboard Sync
```
[Host changes state on Phone] -> DjPartyViewModel updates state
  -> BillboardHostServer broadcasts BillboardStateSnapshot via WebSocket
    -> BillboardClientManager on Tablet receives JSON payload
      -> BillboardScreen updates UI instantly
```

---

## 5. Development & Testing Instructions

### Prerequisites
* Android Studio Ladybug (or newer)
* JDK 11 / Kotlin 2.0+
* Android SDK 37 (Min SDK 24)

### Running Unit Tests
Execute the unit test suite using Gradle:

```bash
./gradlew app:testDebugUnitTest
```

### Test Suites Included
* `GuestRequestManagerTest.kt`: Tests command parsing, language detection, polite prefix/suffix cleaning, interrogative question isolation, and polite shoutouts.
* `ClarificationDialogManagerTest.kt`: Tests clarification state transitions, pre-party early request queueing, party start flushing, host overrides, TTS announcements, and party recap generation.
* `BillboardSyncTest.kt`: Tests WebSocket synchronization models and snapshot serialization.

---

*Document compiled for the DJ-MS Project Repository (`ARCHITECTURE.md`).*
