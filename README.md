# LocalWire — Hyperlocal U.S. Newsroom for Android

> **Modern American Broadsheet meets 120Hz Jetpack Compose fluidity.**  
> Real-time U.S. local newsrooms, live Fahrenheit weather telemetry, offline-first Room caching, and hands-free commute audio briefings — with zero paywalls, zero login friction, and zero API keys required.

![LocalWire App Showcase](docs/screenshots/localwire_showcase.png)

---

## Highlights & Features

- **10 U.S. Metro Desks + ZIP Lookup**  
  Switch instantly between **New York, Los Angeles, San Francisco, Chicago, Austin, Seattle, Boston, Miami, Washington D.C., and Denver** by city, state, or 5-digit ZIP code (`10001`, `94103`, `78701`, etc.).
- **Live Real-Time U.S. Journalism (Zero API Keys)**  
  Concurrently aggregates real HTTPS RSS & Atom feeds from trusted local public radio, civic newsrooms, and national beats (*Gothamist, THE CITY, LAist, KQED, Mission Local, Block Club Chicago, KUT Austin, Texas Tribune, KUOW, WBUR, WLRN, WAMU, CPR News, NPR, PBS NewsHour, ESPN*).
- **Live Local Fahrenheit Weather Telemetry**  
  Powered by Open-Meteo's keyless forecast API with real-time `°F` temperature, feels-like, daily high/low, wind (`mph`), humidity, and an 8-hour commute forecast strip tailored to the selected metro's local time zone.
- **Hands-Free Commute Audio Briefing (`TextToSpeech`)**  
  Built-in U.S. English on-device speech anchor reads your city's top headlines sequentially with a persistent floating mini-player supporting play/pause, skip next/previous, and variable playback speeds (`1.0x`, `1.25x`, `1.5x`).
- **Editorial Broadsheet Design & Midnight Newsroom Mode**  
  Custom local Google Fonts (**Playfair Display** serif headlines, **Plus Jakarta Sans** UI/body, **JetBrains Mono** AP-wire datelines) with one-tap switching between **Warm Newsprint Light** and **Midnight Newsroom Dark** themes.
- **Distraction-Free Broadsheet Reader & Offline Archive**  
  Live reading progress bar, 4-step typography scaler, instant Room-backed bookmarking, reading history, full-text local search, native Android Share Sheet, and direct links to support original local publishers.
- **Adaptive Phone, Foldable & Tablet Layouts**  
  Full edge-to-edge rendering (`enableEdgeToEdge()`) that automatically transitions from a bottom `NavigationBar` on phones to a `NavigationRail` with centered broadsheet reading width on tablets and foldables.

---

## Performance Architecture

LocalWire is engineered from the ground up for instant cold launch and silky-smooth 60/120fps scrolling:

| Layer | Engineering Optimization |
| :--- | :--- |
| **Offline-First SSOT** | Room SQLite (`LocalWireDatabase`) with composite indexes on `(metroId, publishedAtMillis)`, `category`, and `isBookmarked` renders cached headlines immediately on launch while background sync streams fresh stories. |
| **Parallel Wire Ingestion** | `NewsRepository` fetches local & national RSS feeds concurrently via `coroutineScope` + `async` on `Dispatchers.IO` with per-feed timeout isolation and a 15 MB OkHttp disk cache. |
| **Zero-Jank Compose Lists** | All domain models are annotated `@Immutable`; `LazyColumn` uses stable `key` and `contentType` slots, with `Flow` mapping offloaded to `Dispatchers.Default`. |
| **Tuned Image Pipeline** | Custom Coil `ImageLoader` configured with 25% RAM memory cache, 50 MB disk cache, crossfade transitions, explicit aspect ratios, and bundled editorial fallback photography. |
| **Zero-Reflection JSON** | Open-Meteo weather DTOs use Moshi KSP code generation (`@JsonClass(generateAdapter = true)`). |

---

## Supported U.S. Metro Desks

| Metro | Sample ZIP | Local Newsrooms |
| :--- | :---: | :--- |
| **New York, NY** | `10001` | Gothamist (WNYC), THE CITY |
| **Los Angeles, CA** | `90012` | LAist 89.3, LA Times California |
| **San Francisco, CA** | `94103` | KQED Bay Area, Mission Local |
| **Chicago, IL** | `60601` | Block Club Chicago, WTTW News |
| **Austin, TX** | `78701` | KUT 90.5 Austin, Texas Tribune |
| **Seattle, WA** | `98101` | KUOW 94.9, Cascade PBS |
| **Boston, MA** | `02108` | WBUR 90.9, Universal Hub |
| **Miami, FL** | `33131` | WLRN 91.3, Miami New Times |
| **Washington, DC** | `20001` | WAMU 88.5, PBS NewsHour |
| **Denver, CO** | `80202` | CPR News, Denverite |

*National beats included across every metro: NPR U.S. Desk, NPR Politics, NPR Economy, NPR Technology, NPR Science & Health, and ESPN Sports.*

---

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material Design 3, Navigation Compose
- **Architecture**: MVVM (`ViewModel` + `StateFlow` + `collectAsStateWithLifecycle`) & Repository Pattern
- **Networking**: OkHttp 4 (with HTTP caching), Retrofit 2, Moshi (KSP codegen), Android `XmlPullParser`
- **Persistence**: Room (KSP) for offline article cache & reading history, Jetpack DataStore for user preferences
- **Media & Audio**: Coil 2 (`AsyncImage`), Android `TextToSpeech` (`Locale.US`)

---

## Project Structure

```text
app/src/main/java/com/example/
├── LocalWireApplication.kt        # OkHttp cache, Coil ImageLoader, Room & Repository wiring
├── MainActivity.kt                # Edge-to-edge adaptive NavigationBar / NavigationRail shell
├── audio/
│   └── BriefingPlayer.kt          # Hands-free TextToSpeech audio briefing engine
├── data/
│   ├── local/                     # Room entities, reactive NewsDao, DataStore preferences
│   ├── model/                     # UsMetroCatalog (10 U.S. cities), @Immutable UI models
│   ├── remote/                    # Fast RSS/Atom XmlPullParser & Open-Meteo Retrofit API
│   └── repository/                # Concurrent offline-first NewsRepository
└── ui/
    ├── components/                # Broadsheet cards, Breaking ticker, Mini audio player, City picker
    ├── screens/                   # FrontPage, LocalPulse, Saved Archive, Editorial Reader
    ├── theme/                     # Newsprint Light & Midnight Dark palettes + bundled fonts
    └── viewmodel/                 # LocalWireViewModel & U.S. editorial time formatter
```

---

## Building & Running

1. Clone this repository and open it in **Android Studio** (or build directly with Gradle).
2. No API keys or `.env` configuration are needed — all public U.S. RSS feeds and Open-Meteo weather endpoints work out of the box.
3. Build the debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
4. Install and launch on any Android device or emulator running **Android 7.0 (API 24)+**.
