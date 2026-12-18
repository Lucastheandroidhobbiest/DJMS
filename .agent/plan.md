# Project Plan

An Android app called DJ-MS (Digital DJ Party Assistant) where the host registers their Spotify account, sets party start and end times, sees a huge start party button with a prompt to text, announces an intro speech ("Sup, everyone? - this is your DJ-MS speaking on behalf of [host-name]..."), handles guest text requests to queue songs after current playing music on Spotify or share words with fellows (fading music while speaking), supports key voice/text commands announced aloud, and handles invalid guest requests with interactive yes/no conversational follow-ups.

## Project Brief

# Project Brief: DJ-MS (Digital DJ Party Assistant)

## Features (MVP)

1. **Host Setup & Dashboard**: 
   - Spotify account integration and authorization.
   - Party start/end time configuration.
   - Prominent "Start Party" action button with automated guest text invitation instructions.

2. **Automated Voice & Text Announcements**:
   - Synthesizes and announces custom DJ intro speeches (e.g., *"Sup, everyone? — this is your DJ-MS speaking on behalf of [host-name]..."*).
   - Manages audio ducking (fading background music) during live voice/text announcements and guest shoutouts.

3. **Smart Guest Request & Queue Management**:
   - Ingests guest text messages for song requests and shoutouts.
   - Automatically queues valid song requests right after the currently playing track via Spotify API.
   - Interactive conversational yes/no follow-up mechanism to handle invalid or ambiguous guest requests.

---

## High-Level Technical Stack

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose (Material 3)
- **Navigation**: **Jetpack Navigation 3** (State-driven navigation model)
- **Adaptive Layouts**: **Compose Material Adaptive** library for responsive layouts across phones, foldables, and tablets
- **Concurrency**: Kotlin Coroutines & Flow (for real-time message processing and playback state monitoring)
- **APIs & System Services**: 
  - Spotify Web API / App Remote SDK (playback control & queue management)
  - Android Text-to-Speech (TTS) Engine (for DJ voice announcements and speech synthesis)
  - Telephony / SMS APIs (for guest request reception)

## Implementation Steps
**Total Duration:** 8m 14s

### Task_1_HostDashboardAndSpotify: Implement Host Setup & Dashboard UI with Spotify login integration, party start/end schedule settings, and Start Party trigger.
- **Status:** COMPLETED
- **Updates:** Successfully implemented Host Setup & Dashboard UI with Spotify connection, party scheduling, huge Start Party button with SMS instructions, and DjPartyViewModel. Tested and verified build.
- **Acceptance Criteria:**
  - Project builds successfully
  - Host dashboard displays Spotify connection status and schedule inputs
  - Start Party button initiates party session state
  - App does not crash
- **Duration:** 2m 48s

### Task_2_TtsAndAudioDucking: Implement Android Text-to-Speech (TTS) engine for automated DJ voice announcements and music ducking/fading control.
- **Status:** COMPLETED
- **Updates:** Successfully implemented DjTtsManager for text-to-speech announcements and intro speech, AudioDuckingManager for music ducking/fading, and integrated them into DjPartyViewModel and HostDashboardScreen. Build and unit tests verified successfully.
- **Acceptance Criteria:**
  - TTS engine initializes successfully
  - DJ voice announcements synthesize and play speech correctly
  - Audio ducking/fading mechanism lowers music playback during announcements
  - Build pass and app does not crash
- **Duration:** 54s

### Task_3_SmsParsingAndQueueManagement: Implement automated SMS request parsing (simulated inbox/broadcast receiver for song requests and shoutouts) and Spotify queue management with interactive clarification flow.
- **Status:** COMPLETED
- **Updates:** Successfully implemented GuestRequestManager, SmsBroadcastReceiver, ClarificationDialogManager, SpotifyQueueManager, and GuestSimulatorScreen. Handled guest SMS parsing, command detection, yes/no conversational clarification flows, and Spotify queue management with audio ducking. Verified build and tests.
- **Acceptance Criteria:**
  - SMS broadcast receiver or simulator parses incoming guest song requests and shoutouts
  - Interactive yes/no clarification conversation flow functions correctly
  - Approved requests are added to the Spotify queue
  - Build pass and app does not crash
- **Duration:** 1m 46s

### Task_4_AdaptiveUiRunAndVerify: Implement responsive adaptive UI using Compose Material Adaptive across phone, tablet, and desktop viewports, and execute final Run and Verify checks.
- **Status:** COMPLETED
- **Updates:** Successfully verified application stability, adaptive UI on tablet/foldable emulator, and core features (Spotify login, party schedule, TTS intro with audio ducking, SMS request parsing, queue management, and yes/no clarification flow). All tests passed.
- **Acceptance Criteria:**
  - Adaptive layouts adapt smoothly across window sizes and orientations
  - critic_agent verifies application stability (no crashes)
  - Confirmed alignment with user requirements and core features
  - Make sure all existing tests pass, build pass, and app does not crash
- **Duration:** 2m 46s

