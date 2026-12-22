# DJ-MS Code Notes & Apartment Complex Architecture Skill

This skill defines the standard for documenting Kotlin source files in the **DJ-MS** project. It enforces top-level file header notes, uses an intuitive "Apartment Complex" mental model to map visual and functional layers, establishes rules for detecting and preserving user-authored code edits (`// My code here`), and reinforces Lucas's authentic personal craftsmanship philosophy.

---

## 1. Top-Level File Header Notes (KDoc)

Every Kotlin file created or modified in DJ-MS should include a concise top-level KDoc header right below `package`:

```kotlin
package com.example.dj_ms.ui.screen

/**
 * =============================================================================
 * 🏢 FILE ARCHITECTURE & PURPOSE: HomeScreen.kt
 * =============================================================================
 * Role: Master Controller Home Screen & Event Steering Hub
 * 
 * 🏬 APARTMENT COMPLEX VISUAL BREAKDOWN:
 * ├── 👑 PENTHOUSE (Top Bar): Host title, Live SMS toggle, Status Banner, Flag picker
 * ├── 🔊 3rd FLOOR (Now Playing Deck): Song title, Album art, Play/Pause, Volume ducking
 * ├── 🗓️ 2nd FLOOR (Event Schedule & Bar Hub): Dinner Countdown & Fridge Beverage Hub
 * ├── ⚡ 1st FLOOR (Direct Shortcuts Grid): Pre-Party Planner, DJ Deck, Guest List, Billboard Sync
 * └── ⚓ BASEMENT (Dialog Containers): Guest wish walk-up dialogs & speaker output dialogs
 * =============================================================================
 */
```

---

## 2. The "Apartment Complex" Mental Model

When structuring complex screens or architecture components, visualize the layout like an **Apartment Complex**:

1. 👑 **Penthouse / Roof (Header Level)**
   - Status indicators, party mode banners, language flag pickers, top app bars.
2. 🏬 **Upper Floors (Primary Feature Decks)**
   - Now Playing card, DJ Faders, Queue decks, Billboard slideshow screens.
3. 🏪 **Ground Floor (Interactive Services & Tools)**
   - Pre-Party Planner, Guest List & SMS approvals, Bar & Fridge beverage tracker, shortcut buttons.
4. ⚓ **Foundation & Basement (Data Engine)**
   - ViewModel StateFlows, WebSocket Sync Engine (`BillboardHostServer`), Audio Ducking, DataStore repositories.

---

## 3. Preserving User Customizations (`// My code here`)

The developer will mark custom edits and feature additions with inline comments:
- `// My code here`
- `// where I made changes`
- `// User edit: ...`

### Critical Rules for User-Annotated Code:
1. **Never Overwrite or Delete:** Do not erase, refactor away, or discard lines surrounded by or annotated with user comments.
2. **Build Around User Code:** Integrate new features seamlessly around the user's custom additions.
3. **Respect Custom Intent:** Treat user-annotated code blocks as higher priority than automated refactorings.

---

## 4. Personal Craftsmanship & Authentic Style Philosophy 🎨

> **Remind Lucas:** We are NOT trying to replicate massive, corporate Nintendo games or multimillion-dollar Hollywood productions! Those giant competitions belong to corporate studios.

### Core Project Mindset:
1. **Authentic Personal Style:** Focus on delivering Lucas's own unique creative style, custom FL Studio arcade music, and personal craftsmanship built specifically for his network of family and friends.
2. **FL Studio Arcade Music:** Lucas focuses on creating high-energy, custom chiptune & arcade background music in FL Studio for races, trivia quizzes, and party games.
3. **In-App Procedural Sound FX:** Kotlin code procedurally synthesizes 8-bit sound effects (countdown beeps, item pickup chimes, engine revs, buzzers) to perfectly complement Lucas's FL Studio music.
4. **Zero Pressure & Max Fun:** The goal is engaging, fun, local ecosystem experiences—built with pride and personal style!
