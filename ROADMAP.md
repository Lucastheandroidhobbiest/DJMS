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
  * Displays the schedule for speeches by the host or guests upon a request to DJ-MS, tracking the scheduled party timeline to ensure all requests can be fulfilled—unless the party is wrapping up soon, in which case guests are informed on text or through the speakers.
* **Step 3: Device Setup Wizard:**
  * Provides a clear, step-by-step setup wizard walking hosts through Bluetooth, Wi-Fi/Hotspot, AUX, and device pairing.
  * As the host prepares connections, a large checkmark appears with *"Connection established — click next to proceed"*.
  * Presents instructions step-by-step (one at a time) rather than a long, overwhelming checklist to keep setup easy and effortless.
* **Conversational SMS Requests:** Guests can request songs, ask to speak on the mic, or send shoutouts via standard SMS in English or Danish without needing an app download.

---
## our goals

  * 2026/12/22
  * Morning: not scheduled, but I'm giving a "sound", when I'm ready 
  * assessment for bugs & UI-tweaking, as soon as I'm by the keys to instruct
  * There are still minor things to be addressed, such as removing the GDPR notice - and keep the friendly note that names and additional data is logged for the entirety of the party 
  * I wish to have a guide within the project, detailing, how I add new tabs, link them to buttons, that triggers an animation, or switch between sections of the app
  * lunchbreak between 12:00 or 13:00
  * afternoon: not scheduled
  * app-testing and further tuning
  * evening: not scheduled
  * Development wrapup, before bedtime, at least after 23:00
  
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

### Phase 2: Refinements & User Experience Enhancements (Completed)
- [x] **Custom Billboard Visual Themes:** Support for a collection of background themes (*Neon Nights*, *Midnight Gold*, *Cyberpunk*, *Sunset Party*, *Crisp Light*, *Luxury Obsidian*), dark/light modes, and dynamic event color palettes on the billboard slideshow (the tablet).
- [x] **Enhanced Offline Fallback:** Local media library & demo playback fallback when Spotify internet connection is temporarily unavailable.
- [x] **Improved Showcasing on Tablet/Billboard:** Max 100% screen brightness (`BRIGHTNESS_OVERRIDE_FULL`) and strict sensor landscape orientation (`SCREEN_ORIENTATION_SENSOR_LANDSCAPE`) throughout the entire event.
- [x] **Refined App Design for Phone & Pre-Party Planner:** Dedicated Pre-Party Master Planner screen (`PrePartyPlannerScreen`) and easily accessible, clearly labeled shortcut buttons on `HomeScreen` (Pre-Party Planner, DJ Mix Deck, Guest List, Billboard Sync, Bar Orders, Master Settings) with back navigation to Home.
- [x] **Multi-Device Responsive Element Scaling:** Auto-calculated scale bounds across phone and tablet display resolutions.
- [x] **Custom App Launcher Icon:** High-quality vector vinyl turntable logo applied to Android launcher so both Phone and Tablet displays present a distinct DJ-MS launcher icon.


### Phase 3: Long-Term Innovations (Future Expansion)
- [ ] **Media3 Chromecast Bigscreen Integration:** Cast the living room billboard & spectator scoreboard directly to any Wi-Fi TV/Chromecast so guests can cheer on active players.
- [ ] **Timed Local Party Arcade (2-3 min rounds):** Fast-paced 2 to 4 player party rounds with local Wi-Fi / Bluetooth phone & Galaxy Watch 8 controllers and automatic player rotation.
- [ ] **Original Custom DJ-MS Mascot Character Cast (Zero Copyright Issues):**
  - 🎧 **DJ Vinyl Victor** (Turntable Hamster)
  - 🎷 **Saxophone Sam** (Neon Jazz Cat)
  - 🥁 **Beatbox Bear** (Bass Bear)
  - 🔊 **Subwoofer Sally** (Speaker Bunny)
  - 🎹 **Synth Synthia** (Keytar Fox)
- [ ] **AI-Driven Crowd Vibe Matching:** Intelligent recommendation engine suggesting seamless transitions based on selected guest genres and repeat requests.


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
