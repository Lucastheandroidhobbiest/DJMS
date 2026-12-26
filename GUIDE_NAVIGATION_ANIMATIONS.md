# DJ-MS Developer Master Guide: Architecture, Navigation, Audio, Sync & Customization

This guide provides a comprehensive, self-contained reference manual for the **DJ-MS** codebase. Use this guide to understand the system architecture, customize UI screens, add new navigation routes, tune audio ducking and speech triggers, modify localizations, and extend real-time phone-to-tablet synchronization.

---

## 1. Project Architecture & File Map

DJ-MS is built as a single Android application supporting dual device roles (**Phone Master Controller** and **Tablet Billboard Display**) using Jetpack Compose, Jetpack Navigation 3 (`NavDisplay`), Kotlin Coroutines/Flow, and a sub-second WebSocket synchronization engine.

### Core File Structure
```
app/src/main/java/com/example/dj_ms/
├── MainActivity.kt                      # Main Activity, Navigation 3 routes, permissions launchers
├── audio/
│   ├── AudioDuckingManager.kt           # System audio media volume ducking & volume fading
│   └── DjTtsManager.kt                  # Text-To-Speech engine (Danish / English speech synthesis)
├── manager/
│   ├── ClarificationDialogManager.kt    # Guest SMS chat log processing, clarification & speech handling
│   └── HostVoiceRecorderManager.kt      # Natural host voice recording & playback
├── model/
│   ├── GuestCommand.kt                  # Parsed guest SMS commands (SONG_REQUEST, SPEAK, SHOUTOUT, etc.)
│   ├── GuestLanguage.kt                 # Language enum (ENGLISH, DANISH)
│   ├── HostSettings.kt                  # Event configuration, schedule, menu, venue rules & theme
│   ├── PartySession.kt                  # Active event state (party phase, timing, song metadata)
│   └── QueueTrack.kt                    # Track data model
├── sms/
│   ├── GuestRequestManager.kt           # Natural language SMS command parser & keyword matcher
│   └── SmsBroadcastReceiver.kt          # Android SMS receiver
├── spotify/
│   ├── SpotifyAuthManager.kt            # Spotify OAuth 2.0 PKCE authentication
│   ├── SpotifyQueueManager.kt           # Queue management, playback controls & device activation
│   └── SpotifyWebApiClient.kt           # Spotify Web API client (player, queue, volume, devices)
├── sync/
│   ├── BillboardClientManager.kt        # Tablet WebSocket / HTTP client polling (700ms interval)
│   ├── BillboardHostServer.kt           # Phone WebSocket / HTTP server (port 8765)
│   └── BillboardSyncModels.kt           # BillboardSnapshot payload data model
├── ui/
│   ├── components/
│   │   ├── BillboardLinkDialog.kt       # Wi-Fi host discovery & IP pairing dialog
│   │   ├── DinnerMenuAndFridgeBarDialog.kt # Evening menu & self-service beverage collection hub
│   │   ├── DjMsLogo.kt                  # Vinyl turntable animated logo composable
│   │   ├── LanguagePickerOverlay.kt     # Danish / English language selector
│   │   └── SpeakerOutputDialog.kt       # Bluetooth & audio output selector
│   ├── preview/
│   │   └── AllScreensPreview.kt         # Comprehensive Android Studio side-by-side previews
│   ├── screen/
│   │   ├── BarOrdersLogScreen.kt        # Drink collection log & payment tracking
│   │   ├── BillboardScreen.kt           # Tablet Billboard slideshow display & practical standby
│   │   ├── DeviceSetupWizardScreen.kt   # 8-step device binding & setup wizard
│   │   ├── DjMixDeckScreen.kt           # DJ faders, crowd drops & queue deck
│   │   ├── GuestListScreen.kt           # Permitted phone numbers & SMS approvals
│   │   ├── HomeScreen.kt                # Master controller home screen & live shortcuts
│   │   ├── HostDashboardScreen.kt       # Master host dashboard & settings
│   │   ├── PartyRecapScreen.kt          # Event summary recap & post-party guest data cleanup
│   │   ├── PracticalPrePartyNotesScreen.kt # Event preparation notes & friendly guest info
│   │   └── PrePartyPlannerScreen.kt     # Pre-party master planner
│   └── strings/
│       └── DjStrings.kt                 # Danish & English string definitions
└── viewmodel/
    └── DjPartyViewModel.kt              # Central ViewModel managing state flows & business logic
```

---

## 2. Navigation 3: How to Add New Screens & Tabs

DJ-MS uses **Jetpack Navigation 3 (`androidx.navigation3`)** with type-safe `@Serializable` navigation keys.

All top-level navigation routes are declared and wired in [`MainActivity.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/MainActivity.kt).

### Step-by-Step Guide to Add a New Route (e.g., `VIPLoungeRoute`):

1. **Declare the Route Key:**
   In [`MainActivity.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/MainActivity.kt), add a new `@Serializable` data object:
   ```kotlin
   @Serializable
   private data object VIPLoungeRoute : NavKey
   ```

2. **Add the NavEntry in `NavDisplay`:**
   Inside `entryProvider` in `NavDisplay` ([`MainActivity.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/MainActivity.kt)):
   ```kotlin
   is VIPLoungeRoute -> NavEntry(key) {
       VIPLoungeScreen(
           hostSettings = hostSettings,
           appLanguage = appLanguage,
           onBack = {
               if (backStack.size > 1) {
                   backStack.removeLastOrNull()
               }
           }
       )
   }
   ```

3. **Add a Button Callback to `HomeScreen.kt`:**
   In [`HomeScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/HomeScreen.kt):
   ```kotlin
   Surface(
       onClick = onOpenVIPLounge,
       shape = RoundedCornerShape(16.dp),
       color = MaterialTheme.colorScheme.primaryContainer
   ) {
       Row(modifier = Modifier.padding(12.dp)) {
           Icon(Icons.Rounded.Star, contentDescription = null)
           Text("VIP Lounge")
       }
   }
   ```

4. **Wire the Navigation Action in `MainActivity.kt`:**
   When instantiating `HomeScreen`:
   ```kotlin
   HomeScreen(
       // ...
       onOpenVIPLounge = { backStack.add(VIPLoungeRoute) }
   )
   ```

5. **TopAppBar Navigation Back Button:**
   Always include a back button in your composable screen header:
   ```kotlin
   TopAppBar(
       title = { Text("VIP Lounge") },
       navigationIcon = {
           IconButton(onClick = onBack) {
               Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
           }
       }
   )
   ```

---

## 3. String Localization & Language Switching

All UI strings are centralized in [`DjStrings.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/strings/DjStrings.kt).

### How Strings Work:
- `GuestLanguage.ENGLISH` returns `englishStrings` (Default fallback).
- `GuestLanguage.DANISH` returns `danishStrings`.
- Composable screens access strings via:
  ```kotlin
  val isDanish = appLanguage == GuestLanguage.DANISH
  val s = remember(appLanguage) { djStrings(appLanguage) }
  ```

### Adding New Translated Strings:
1. Open [`DjStrings.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/strings/DjStrings.kt).
2. Add the new field to data class `DjStrings`:
   ```kotlin
   val myNewButton: String
   ```
3. Add the Danish translation in `danishStrings`:
   ```kotlin
   myNewButton = "Min nye knap"
   ```
4. Add the English translation in `englishStrings`:
   ```kotlin
   myNewButton = "My New Button"
   ```
5. Reference `s.myNewButton` in your composables!

---

## 4. Audio Volume, Mic Ducking & Speech Triggers

DJ-MS provides professional audio ducking to lower music volume whenever the host speaks or makes an announcement.

### Key Audio Components:
- **`AudioDuckingManager.kt`**: Controls system media volume ducking (`acquireDuck` / `releaseDuck`).
  - `DUCK_REASON_GUEST_SPEECH`: Ducks music volume to ~20-30%.
- **`DjTtsManager.kt`**: Manages Text-To-Speech speech synthesis.
  - Defaults to Danish (`da-DK`) or English (`en-US`).
  - Guards against speech when unlinked over Wi-Fi (`isWifiLinked == false`).
- **`HostVoiceRecorderManager.kt`**: Plays natural host recorded voice prompts instead of TTS.

### How Host Speech Mode Works:
1. When the host taps **"Mic / Talk"** or sends a speech command (`"speech"`, `"talk"`, `"speak"`, `"tal"`):
   - `GuestRequestManager.kt` identifies `GuestCommandType.SPEAK`.
   - `ClarificationDialogManager.kt` calls `audioFader.acquireDuck(DUCK_REASON_GUEST_SPEECH)`.
   - Music volume ducking activates immediately without queuing a song.
2. When speech ends (host taps **"Done Speaking"** or sends `"done"` / `"færdig"`):
   - `audioFader.releaseDuck(DUCK_REASON_GUEST_SPEECH)` restores music to 100% full party volume.

---

## 5. SMS Command Parser & Keyword Tuning

SMS commands are parsed in [`GuestRequestManager.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/sms/GuestRequestManager.kt).

### Keyword Sets in `GuestRequestManager.kt`:
- **Speech Commands (`EN_SPEAK_PHRASES` & `DA_SPEAK_PHRASES`):**
  Matches: `"speech"`, `"talk"`, `"speak"`, `"mic"`, `"toast"`, `"tale"`, `"mikrofon"`, `"dæmp"`, `"daemp"`, `"TAL"`, `"SPEAK"`.
- **Done Speaking Commands (`EN_DONE_PHRASES` & `DA_DONE_PHRASES`):**
  Matches: `"done"`, `"finished"`, `"im done"`, `"færdig"`, `"faerdig"`, `"skru op"`.
- **Song Request Prefixes (`EN_SONG_PREFIXES` & `DA_SONG_PREFIXES`):**
  Matches: `"play "`, `"request "`, `"queue "`, `"spil "`, `"afspil "`, `"sæt "`.
- **Shoutout Prefixes (`EN_SHOUTOUT_PREFIXES` & `DA_SHOUTOUT_PREFIXES`):**
  Matches: `"shoutout "`, `"hilsen "`, `"hils "`, `"råb "`.

To add new keywords, update the sets in [`GuestRequestManager.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/sms/GuestRequestManager.kt).

---

## 6. Real-Time Instant Device Synchronization (Phone $\leftrightarrow$ Tablet)

Real-time dual-device synchronization operates over WebSocket / HTTP between Phone (`BillboardHostServer.kt`) and Tablet (`BillboardClientManager.kt`).

### How Real-Time Sync Operates:
1. **Host Phone (`BillboardHostServer.kt`):**
   - Runs a server on port `8765`.
   - Builds `BillboardSnapshot` containing `hostSettings`, `activeSession`, `currentTrack`, `queue`, `messages`, `appLanguage`, etc.
2. **Tablet Billboard (`BillboardClientManager.kt`):**
   - Polls host server every **700ms** (`POLL_INTERVAL_MS = 700L`).
   - Receives updated `BillboardSnapshot` and updates UI state flow `_latestSnapshot`.
3. **Instant IRL Updates:**
   - Edits to venue rules, menu, schedule, theme, or language on the phone sync to the tablet display in **under 1 second**.

---

## 7. Event Schedule Clocks & Countdowns

Schedule calculations are handled in [`DjPartyViewModel.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/viewmodel/DjPartyViewModel.kt):

### Key Functions:
- **`computeSecondsUntilTime(targetTimeStr)`**:
  Calculates exact remaining seconds from current system clock until a scheduled target time string (e.g. `startTime = "21:00"` or `dinnerStartTime = "18:30"`).
- **`computeDinnerEndTimeMs(dinnerStartTime, dinnerEndTime)`**:
  Calculates exact target timestamp for dinner end based on scheduled `dinnerEndTime`.
- **`formatCountdownLabel(totalSecs)`**:
  Formats seconds into `HH:MM:SS` (for durations $\ge$ 1 hour) or `MM:SS` (for under 1 hour).

---

## 8. Billboard Visual Themes

Visual theme presets are defined in enum `BillboardThemePreset` inside [`BillboardScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/BillboardScreen.kt):

- `NEON_NIGHTS`: Cyan & Pink glowing highlights on dark slate background.
- `MIDNIGHT_GOLD`: Amber gold highlights on deep obsidian background.
- `CYBERPUNK`: Hot pink & electric blue highlights on dark magenta background.
- `SUNSET_PARTY`: Warm orange & magenta highlights on deep aubergine background.
- `CLEAN_LIGHT`: Crisp indigo & emerald highlights on light background.
- `ELEGANT_DARK`: Luxury purple & gold highlights on dark background.

To add a new theme, add an entry to `BillboardThemePreset` with custom colors, gradients, card backgrounds, and text primary/secondary colors.

---

## 9. Jetpack Compose Motion & Animations

DJ-MS utilizes standard Jetpack Compose animation primitives:

### 1. Slide & Screen Transitions (`AnimatedContent`)
Used in [`BillboardScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/BillboardScreen.kt) to crossfade and scale slideshow slides:
```kotlin
AnimatedContent(
    targetState = currentSlide,
    transitionSpec = {
        (fadeIn(animationSpec = tween(850)) + scaleIn(initialScale = 0.97f))
            .togetherWith(fadeOut(animationSpec = tween(650)) + scaleOut(targetScale = 0.985f))
    },
    label = "billboardSlideshow"
) { slide -> ... }
```

### 2. Expandable Containers (`AnimatedVisibility`)
Used in [`PrePartyPlannerScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/PrePartyPlannerScreen.kt):
```kotlin
AnimatedVisibility(visible = isDinnerEnabled) {
    // Expandable inputs
}
```

### 3. Animated State Morphing (`animateColorAsState` & `animateFloatAsState`)
Used in [`DjMixDeckScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/DjMixDeckScreen.kt) for crowd drop buttons.

### 4. Continuous Spinning Motion (`rememberInfiniteTransition`)
Used in [`DjMsLogo.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/components/DjMsLogo.kt) for spinning vinyl turntable graphics:
```kotlin
val transition = rememberInfiniteTransition(label = "vinyl_spin_anim")
val spinDegrees by transition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(animation = tween(durationMillis = 4200, easing = LinearEasing)),
    label = "vinylSpin"
)
```

---

## 10. Building & Testing Commands

Run these terminal commands from the root directory `C:/Users/lucas/AndroidStudioProjects/DJMS`:

- **Run Unit Test Suite (26 tests):**
  ```bash
  ./gradlew app:testDebugUnitTest
  ```
- **Assemble Debug APK:**
  ```bash
  ./gradlew app:assembleDebug
  ```
- **Check Git Status:**
  ```bash
  git status
  ```
- **Commit & Push Latest Changes:**
  ```bash
  git add .
  git commit -m "Your commit message"
  git push
  ```
