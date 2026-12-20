# DJ-MS Project Roadmap & Vision Plan

This document outlines the core vision, feature milestones, architectural goals, and future expansion plans for the **DJ-MS** live event DJ master controller and presentation system.

---

## 1. Vision Statement & Core Goals

**DJ-MS** is designed to transform live event DJing, party hosting, and wedding celebrations by combining a master controller phone with an interactive billboard display tablet.

### Core Product Vision
* **Step 1: Phone Master Controller:**
  * The phone is the master controller for the "billboard".
  * It holds all key functions that update the tablet in real-time in response to toggles and button clicks from the phone.
  * The entire party experience, playback, speech ducking, guest permissions, and schedules are prepared and controlled here.
* **Step 2: Tablet Billboard Display:**
  * Displays the latest Top 3 requests that will play after the current song.
  * Displays a culinary menu for the guests if food/catering is provided throughout the day.
  * Displays the schedule for speeches by the host or guests upon a request to DJ-MS, tracking the scheduled party timeline to ensure all requests can be fulfilled—unless the party is wrapping up soon, in which case guests are informed.
* **Step 3: Device Setup Wizard:**
  * Provides a clear, step-by-step setup wizard walking hosts through Bluetooth, Wi-Fi/Hotspot, AUX, and device pairing.
  * As the host prepares connections, a large checkmark appears with *"Connection established — click next to proceed"*.
  * Presents instructions step-by-step (one at a time) rather than a long, overwhelming checklist to keep setup easy and effortless.
* **Conversational SMS Requests:** Guests can request songs, ask to speak on the mic, or send shoutouts via standard SMS in English or Danish without needing an app download.

---

## 2. Phased Development Roadmap

### Phase 1: Core System & Conversational Engine (Completed)
- [x] **Dual-Device Master & Billboard Architecture:** Real-time local Wi-Fi / Hotspot WebSocket synchronization between Phone (`BillboardHostServer`) and Billboard Tablet (`BillboardClientManager`).
- [x] **Spotify Web API Integration:** OAuth2 PKCE auth, track search, queue management, volume control, track seeking, and hybrid queue reordering.
- [x] **Conversational SMS Request Engine:** Danish & English natural language parser (`GuestRequestManager`) with polite question prefix handling (*"Can you play..."*, *"Må jeg ønske..."*), multi-suffix trimming (*"please"*, *"tak gerne"*), and interrogative question isolation (*"Where is the DJ?"*).
- [x] **Automated Guest Permitting & Welcome SMS:** One-tap guest list approval and manual phone number permitting (`GuestListScreen`) with automated welcome & clear instruction SMS replies.
- [x] **Host Natural Voice Prompts (TTS Override):** On-device voice recorder (`HostVoiceRecorder`) allowing the host to record their natural human voice for announcements (*Party Intro*, *Dinner Hour*, *Commands*, *Mic Speech*, *Outro*) with a master toggle (`useRecordedVoiceOverride`) to override synthetic TTS.
- [x] **Direct Guest List Shortcut:** 1-tap Guest List & SMS Approval shortcut button on `HomeScreen` during live events.
- [x] **Caution Removal Confirmation:** Safe guest removal dialogs on `GuestListScreen` preventing accidental deletions without sending rejection texts.
- [x] **Freeform Song & Artist SMS Requests:** Direct freeform song title + artist requests (e.g., *"Papirsklip Kim Larsen"*, *"Uptown Funk Bruno Mars"*) with personal per-number confirmation prompts.
- [x] **Pre-Party & Dinner Hour Early Wishes:** Pre-party song request queuing (`isPrePartyOrDinner == true`), SMS confirmation promising playback at party start or host override, automatic party start flushing, and host immediate override controls on `HomeScreen`.
- [x] **Audio Ducking & Speech Synthesis:** Danish & English Text-To-Speech announcements (`DjTtsManager`) with transient system audio ducking (`AudioDuckingManager`).
- [x] **Interactive DJ Mix Deck:** Fader controls, crowd mute-drop button (*"HEY!"*), and queue manipulation (`DjMixDeckScreen`).
- [x] **Comprehensive Party Recap:** End-of-party summary capturing party stats, total wishes, top requesters, requested tracks, shoutouts, and mic speakers (`PartyRecapScreen`).

### Phase 2: Refinements & User Experience Enhancements (In Progress / Next Up)
- [ ] **Custom Billboard Visual Themes:** Support for custom background themes, dark/light modes, and dynamic event color palettes on the billboard slideshow.
- [ ] **Enhanced Offline Fallback:** Local media library playback fallback when Spotify internet connection is temporarily unavailable.
- [ ] **Companion Remote Expansion:** Additional remote controls for companion phone devices joining as secondary host controllers.
- [ ] **Expanded Multi-Lingual Locales:** Additional language options for SMS parsing and speech synthesis (e.g. Swedish, German).

### Phase 3: Long-Term Innovations (Future Expansion)
- [ ] **Cloud Party Recap Sync:** Optional cloud backup and shareable web links for host party recaps.
- [ ] **AI-Driven Crowd Vibe Matching:** Intelligent recommendation engine suggesting seamless transitions based on guest wish genres.

---

## 3. Architectural Invariants

When developing future features for DJ-MS, maintain these strict engineering standards:
* **Offline-First Networking:** Host server and billboard client communication must operate seamlessly on local Wi-Fi / Hotspot without relying on external cloud servers.
* **Unidirectional Data Flow:** UI components observe state flows from `DjPartyViewModel` and dispatch user intent actions back to the ViewModel.
* **Non-Blocking Main Thread:** Heavy I/O, network requests, and database persistence must execute on appropriate Coroutine Dispatchers (`Dispatchers.IO`).
* **Defensive SMS Input Processing:** All incoming SMS strings must be normalized and sanitized safely without throwing unhandled parsing exceptions.
* **Audio Ducking Safety:** Always release audio focus ducking locks in `finally` blocks to guarantee music volume is restored properly.

---

## 4. Verification Checklist

Before merging new features or refactoring codebase logic:
- [ ] Run the complete unit test suite: `./gradlew app:testDebugUnitTest`.
- [ ] Verify SMS command parsing for `SONG_REQUEST`, `SHOUTOUT`, `SPEAK`, `QUEUE_STATUS`, and `PERSONAL_MESSAGE`.
- [ ] Verify pre-party early request queuing and host override SMS notifications.
- [ ] Test WebSocket synchronization between phone server and billboard client.
- [ ] Confirm TTS speech announcements and audio ducking volume fading.
