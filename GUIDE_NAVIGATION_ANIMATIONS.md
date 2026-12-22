# DJ-MS Developer Guide: Navigation, Tabs, Button Links & Compose Animations

This guide explains step-by-step how to add new screens/tabs, wire button links back and forth to the `HomeScreen`, and implement smooth Jetpack Compose animations and transitions across the **DJ-MS** project.

---

## 1. Project Navigation Architecture Overview

DJ-MS uses **Jetpack Navigation 3 (`androidx.navigation3`)** with type-safe `@Serializable` navigation keys and `NavDisplay`.

All top-level navigation routes are managed in [`MainActivity.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/MainActivity.kt).

### Current Navigation Routes in DJ-MS:
- `HomeRoute`: Live Event Master Controller & Standby Home Screen ([`HomeScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/HomeScreen.kt))
- `PrePartyPlannerRoute`: Pre-Party Event Planner Hub ([`PrePartyPlannerScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/PrePartyPlannerScreen.kt))
- `DjMixDeckRoute`: DJ Faders, Crowd Drops & Queue Deck ([`DjMixDeckScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/DjMixDeckScreen.kt))
- `GuestListRoute`: Permitted Phone Numbers & Guest SMS Approval ([`GuestListScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/GuestListScreen.kt))
- `BarOrdersLogRoute`: Bar & Kiosk Drink Orders Log ([`BarOrdersLogScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/BarOrdersLogScreen.kt))
- `SetupRoute`: Master Host Dashboard & Spotify OAuth Settings ([`HostDashboardScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/HostDashboardScreen.kt))
- `DeviceWizardRoute`: 8-step Device Binding & Speaker Connection Setup Wizard ([`DeviceSetupWizardScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/DeviceSetupWizardScreen.kt))
- `BillboardRoute`: Interactive Billboard Display Slideshow ([`BillboardScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/BillboardScreen.kt))

---

## 2. How to Add a New Screen / Tab Route (Step-by-Step)

To add a new screen or section (e.g. `VIPGuestLoungeRoute`):

### Step 2.1: Define the Navigation Key
In [`MainActivity.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/MainActivity.kt), declare a new `@Serializable` object:

```kotlin
@Serializable
private data object VIPGuestLoungeRoute : NavKey
```

### Step 2.2: Add the NavEntry in NavDisplay
Inside `entryProvider` in `NavDisplay` ([`MainActivity.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/MainActivity.kt)):

```kotlin
is VIPGuestLoungeRoute -> NavEntry(key) {
    VIPGuestLoungeScreen(
        hostSettings = hostSettings,
        onBack = {
            if (backStack.size > 1) {
                backStack.removeLastOrNull()
            }
        },
        appLanguage = appLanguage
    )
}
```

---

## 3. How to Link Buttons to Open Screens & Navigate Back

### Step 3.1: Pass a Navigation Callback to the Composable
On [`HomeScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/HomeScreen.kt):

```kotlin
@Composable
fun HomeScreen(
    // ...
    onOpenVIPLounge: () -> Unit = {}
) {
    // Surface or Button tap triggers the route
    Surface(
        onClick = onOpenVIPLounge,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Row(modifier = Modifier.padding(14.dp)) {
            Icon(Icons.Rounded.Star, contentDescription = "VIP Lounge")
            Text("Open VIP Lounge")
        }
    }
}
```

### Step 3.2: Wire the Callback in `MainActivity.kt`
When instantiating `HomeScreen`:

```kotlin
HomeScreen(
    // ...
    onOpenVIPLounge = { backStack.add(VIPGuestLoungeRoute) }
)
```

### Step 3.3: Always Include TopAppBar Back Button
In your new screen composable:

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

## 4. Jetpack Compose Animations & Visual Effects

DJ-MS utilizes four core animation techniques in Compose:

### 4.1. Screen & Slide Transitions (`AnimatedContent`)
Used in [`BillboardScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/BillboardScreen.kt) to smoothly blend between slideshow decks:

```kotlin
AnimatedContent(
    targetState = currentSlide,
    transitionSpec = {
        (fadeIn(animationSpec = tween(850, easing = FastOutSlowInEasing)) +
            slideInVertically(animationSpec = tween(850, easing = FastOutSlowInEasing)) { it / 16 } +
            scaleIn(initialScale = 0.97f, animationSpec = tween(850, easing = FastOutSlowInEasing)))
            .togetherWith(
                fadeOut(animationSpec = tween(650, easing = FastOutSlowInEasing)) +
                    slideOutVertically(animationSpec = tween(650, easing = FastOutSlowInEasing)) { -it / 20 } +
                    scaleOut(targetScale = 0.985f, animationSpec = tween(650, easing = FastOutSlowInEasing))
            )
    },
    label = "billboardSlideshow"
) { slide ->
    when (slide) {
        NOW_PLAYING -> SlideNowPlaying(...)
        TOP_3_UP_NEXT -> SlideTop3UpNext(...)
        // ...
    }
}
```

### 4.2. Expandable / Collapsible Containers (`AnimatedVisibility`)
Used in [`PrePartyPlannerScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/PrePartyPlannerScreen.kt) when toggling Dinner Hour:

```kotlin
AnimatedVisibility(visible = isDinnerEnabled) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(value = dinnerStart, onValueChange = { ... })
        OutlinedTextField(value = dinnerEnd, onValueChange = { ... })
    }
}
```

### 4.3. Animated Color & Size Transitions (`animateColorAsState` & `animateFloatAsState`)
Used in [`DjMixDeckScreen.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/screen/DjMixDeckScreen.kt) for crowd drop / mute buttons:

```kotlin
val buttonColor by animateColorAsState(
    targetValue = if (isCrowdMuted) Color(0xFFFF2E93) else Color(0xFF1DB954),
    animationSpec = tween(350),
    label = "crowdMuteColor"
)
```

### 4.4. Continuous Spinning & Breathing Ambient Motions (`rememberInfiniteTransition`)
Used in [`DjMsLogo.kt`](file:///C:/Users/lucas/AndroidStudioProjects/DJMS/app/src/main/java/com/example/dj_ms/ui/components/DjMsLogo.kt) for vinyl rotation and halo glow:

```kotlin
val transition = rememberInfiniteTransition(label = "vinyl_spin_anim")
val spinDegrees by transition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 4200, easing = LinearEasing),
        repeatMode = RepeatMode.Restart
    ),
    label = "vinylSpin"
)
```

---

## 5. Summary Checklist for Adding New Features
1. Create new Screen file in `ui/screen/MyNewScreen.kt`.
2. Add `@Serializable private data object MyNewRoute : NavKey` in `MainActivity.kt`.
3. Add `is MyNewRoute -> NavEntry(key) { MyNewScreen(onBack = { backStack.removeLastOrNull() }) }`.
4. Add shortcut button on `HomeScreen.kt` calling `onOpenMyNewScreen`.
5. Run unit tests `./gradlew app:testDebugUnitTest` and assemble debug build `./gradlew app:assembleDebug`.
