# DJ-MS Project Roadmap & Vision Plan

This document outlines the core vision, feature milestones, architectural goals, and future expansion plans for the **DJ-MS** live event DJ master controller and presentation system.

---

## 1. Complete Core Product Vision & Event Lifecycle

**DJ-MS** is designed to transform live event DJing, party hosting, and celebrations by combining a **Phone Master Controller** with an interactive **Tablet Billboard Display**.

```
                       ┌────────────────────────────────────────┐
                       │       DJ-MS EVENT LIFECYCLE            │
                       └──────────────────┬─────────────────────┘
                                          │
    ┌─────────────────────────────────────┴─────────────────────────────────────┐
    ▼                                                                           ▼
┌─────────────────────────────────────────┐   ┌─────────────────────────────────────────┐
│         PHONE (MASTER CONTROLLER)       │   │        TABLET (BILLBOARD DISPLAY)       │
├─────────────────────────────────────────┤   ├─────────────────────────────────────────┤
│ 📱 1. Setup Wizard (Phone / Tablet)     │   │ 🌙 1. Arrival Standby (Dark & Relaxed)  │
│ 📡 2. Wi-Fi Local Connection Status     │   │    • Welcome message, parking & toilets │
│ 📺 3. Pair & Cast Prepared Content Toggle│  │    • Interactive check-in button        │
│ 📋 4. Pre-Party Written Event Notes     │   │ 🏷️ 2. Creative Guest Check-in & Naming  │
│ 💬 5. Friendly Guest Data Notice        │   │    • Freedom of weird/fantasy nicknames │
│ 🎵 6. Guest Name List & Pre-Party Wishes│   │ 🍽️ 3. Dinner Menu Unlock (During Dinner)│
│ 🍽️ 7. Dinner Service Countdown          │   │ 🎆 4. Grand Party Opening Announcement  │
│ 🎆 8. Over-The-Top Opening Announcement │   │ 🍺 5. "I Trust You Bar" Hub Unlocked    │
│ 🚀 9. Live Party Deck & Queue Engine    │   │ 📺 6. Vibrant Billboard Slideshow Deck  │
└─────────────────────────────────────────┘   └─────────────────────────────────────────┘
```

---

### Step-by-Step Experience Breakdown

#### Phone (Master Controller)
- **Setup Wizard:** Select device role—Phone (Master Controller) or Tablet (Billboard Display).
- **Wi-Fi Connectivity Status:** Displays visual connection status between phone and tablet over local Wi-Fi / Hotspot.
- **Cast / Broadcast Toggle:** Master toggle to pair and cast prepared content from phone to tablet (Phone IP/name appears on tablet and is selected).
- **Pre-Party Event Overview:** Written pre-party notes (venue guidance, parking, toilet rules) display on the phone controller.
- **Friendly Guest Data Notice:** Friendly guest note informing that names and numbers are logged for the duration of the party.
- **Guest Registration & Pre-Party Music Suggestions:** Host adds guests, and incoming guests submit early song wishes for the grand party later.
- **Dinner Service Countdown & Grand Party Opening:**
  - Timer counts down to dinner service start.
  - Dinner menu & beverage options unlock first while party timer stays visible at top of screen.
  - As party timer reaches `00:00`, an **over-the-top "Ladies and Gentlemen" Grand Opening announcement** plays before transitioning to the vibrant billboard slideshow!

#### Tablet (Billboard Display)
- **Arrival Standby Screen (Dark & Relaxed):** Upon hugs, handshakes, and greetings, tablet display is dark and relaxed with a welcoming host message detailing parking rules, toilet locations, and a prominent interactive button.
- **Guest Self-Registration & Creative Nicknames:** Tapping the button opens guest check-in history and name/number registration fields.
  - *Freedom of Names:* If guests share similar names, DJ-MS suggests fun unique nicknames, or guests can enter creative/absurd/fantasy nicknames with zero filters holding them back!
- **Dinner Menu Unlock:** Once guests check in, the culinary dinner menu displays during dinner hour.
- **Grand Party Start & "I Trust You Bar" Hub:**
  - When dinner finishes or party timer reaches `00:00`, the grand party starts with an over-the-top Grand Opening announcement.
  - Unlocks the **"I Trust You Bar"** tab where guests register drinks taken in their name. *(Not for tracking/spying, but serving as a fun evening recap so the host knows what beverages were popular for next time!).*
- **Dynamic Song Queue & Party Wrap-Up:**
  - Song requests submitted during arrival/dinner play in the exact order received.
  - Queue plays throughout the party until wrap-up time!

---

## 2. Our Goals & Status

  * **2026/12/25 — Focused Vision Refinement & AI Crowd Vibe Matching:**
    * **Dropped Party Arcade Games & Mascots:** Keeping DJ-MS 100% focused on what makes a live gathering effortless and memorable — **practical guest details, the music experience, dinner service, and the "I Trust You Bar" corner managed seamlessly via guest profiles**.
    * **GDPR Notice Cleanup:** Removed formal GDPR notices while keeping the friendly, transparent guest note explaining that guest names and wishes are logged for the duration of the party and cleared afterwards.
    * **Guest Profile & Data Persistence Hardening:** Synchronized guest profiles across the Guest List, SMS/Kiosk check-ins, and Bar Corner selector, and persisted practical venue notes & billboard themes reliably in DataStore.
    * **AI-Driven Crowd Vibe Matching:** Added an offline-first Crowd Vibe Matcher engine that analyzes live guest wishes, repeat requests, energy levels, and party phase to recommend seamless next tracks with 1-tap queueing.
  * **2026/12/22:**
    * Morning: assessment for bugs & UI-tweaking
    * In-project developer navigation & animation guide ([`GUIDE_NAVIGATION_ANIMATIONS.md`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/GUIDE_NAVIGATION_ANIMATIONS.md))
    * Afternoon: development wrapup & ecosystem skills update

---

## 3. Phased Development Roadmap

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
- [x] **Friendly Guest Note & Practical Focus:** Removed formal GDPR compliance boilerplate in favor of a warm guest data notice, with seamless guest profile syncing across Guest List, Dinner, and the "I Trust You Bar" corner.

### Phase 3: Focused Smart Event Experience
- [x] **AI-Driven Crowd Vibe Matching:** Intelligent offline-first recommendation engine (`CrowdVibeMatcher`) analyzing guest wishes, repeat requests, energy levels, and active party phase to suggest seamless next-track transitions with 1-tap queueing on the Host Controller & DJ Mix Deck.
- [x] **Most Popular Beverage & High-Demand Prediction Model (`HighDemandPredictionModel` + `PopularBeverageAnalyzer`):** Two-stage AI fridge & bar intelligence: scans what there is most of in the fridge (both host-offered stock and guest contributions) to ping the popularity engine, tracks what everyone has taken, computes a dynamic limited-time window (3–60 min based on demand & stash left), triggers an animated milestone banner with 1-tap name reservation on the Tablet Billboard, and announces over the speakers: *"ATTENTION PARTYPEEPS! Pick [this item] from the fridge right now. Beware you should pick your name to reserve this from the tablet!"*
- *(Intentionally dropped: Local party arcade games & mascot characters — keeping DJ-MS purely focused on practical guest info, music flow, dinner service, and the guest-profile-driven bar corner.)*


---

## 4. Architectural Invariants

When developing future features for DJ-MS, maintain these strict engineering standards:
* **Offline-First Networking:** Host server and billboard client communication must operate seamlessly on local Wi-Fi / Hotspot without relying on external cloud servers.
* **Unidirectional Data Flow:** UI components observe state flows from `DjPartyViewModel` and dispatch user intent actions back to the ViewModel.
* **Non-Blocking Main Thread:** Heavy I/O, network requests, and database persistence must execute on appropriate Coroutine Dispatchers (`Dispatchers.IO`).
* **Defensive SMS Input Processing:** All incoming SMS strings must be normalized and sanitized safely without throwing unhandled parsing exceptions.
* **Audio Ducking Safety:** Always release audio focus ducking locks in `finally` blocks to guarantee music volume is restored properly.
