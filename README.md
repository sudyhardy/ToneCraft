# ToneCraft

Android MVP that rewrites rough messages into a chosen tone (Professional, Friendly, Concise, Polite Decline) with length control, side-by-side compare, share/email, and local history.

**Stack:** Kotlin · XML Views · ViewBinding · AndroidX · Material 3 · Coroutines · Espresso

## Architecture

```
com.example.tonecraft/
├── ui/          DraftActivity, CompareActivity, HistoryActivity, HistoryAdapter
├── ai/          AiRewriterService, LiveGrokAiService, FakeRewriterService, PromptBuilder
├── data/        RewriteModels, HistoryStore
└── util/        AppContainer, DraftValidator, TextDiffHelper, EspressoIdlingHelper
```

- **Swappable AI:** `AppContainer.rewriterService` is an `AiRewriterService`. Production uses **xAI Grok** when `XAI_API_KEY` (or `GROK_API_KEY`) is set; tests use `FakeRewriterService`.
- **Default live model:** `grok-3-mini`. Override with `XAI_MODEL` / `GROK_MODEL`.
- **History:** JSON list in `SharedPreferences` (newest first, capped).
- **Intents:** explicit navigation with `@Parcelize` extras, incoming `ACTION_SEND` / `ACTION_PROCESS_TEXT`, outgoing share chooser + `mailto:`.

## How to run the app

### Requirements

| Item | Detail |
|------|--------|
| IDE | Android Studio Hedgehog or newer (recommended) |
| JDK | 17 (bundled with recent Android Studio) |
| Device | Emulator or phone on **API 26+** |
| Package | `com.example.tonecraft` |
| Launcher | `DraftActivity` |

Your machine already has (or needs) an Android SDK path in `local.properties`:

```properties
sdk.dir=/Users/YOU/Library/Android/sdk
```

Android Studio usually creates this file on first open. See `local.properties.example` if you need a template.

### Option A — Android Studio (recommended)

1. **File → Open** this project folder (`Pemrograman Bergerak` — the folder that contains `settings.gradle.kts` and `app/`).
2. Wait for **Gradle sync** to finish.
3. Create or start a device (API 26+).
4. Top toolbar: run configuration **app** → select your emulator/device.
5. Press the green **Run** button.

### Option B — Command line

```bash
./gradlew :app:assembleDebug
./gradlew :app:installDebug
```

### Live AI (xAI Grok)

Live rewrites use the **xAI Grok API** (OpenAI-compatible).

1. Create an API key at [console.x.ai](https://console.x.ai/).
2. Put it in **gitignored** `local.properties`:

```properties
XAI_API_KEY=your_key_here
# optional:
XAI_MODEL=grok-3-mini
```

Aliases also work: `GROK_API_KEY` / `GROK_MODEL`.

Or pass at build time:

```bash
./gradlew :app:assembleDebug -PXAI_API_KEY=your_key_here
```

3. **Rebuild / reinstall**, then tap **Rewrite**.

Endpoint used: `POST https://api.x.ai/v1/chat/completions` with `Authorization: Bearer …`.

### First-run smoke check

1. Launch → tap **Awkward decline** example chip.
2. Tone **Polite Decline** → **Rewrite**.
3. On compare screen: **Show changes**, **Copy**, **Share**, **Email**.
4. **History** → delete an item → **Undo**.

### Troubleshooting

| Problem | Fix |
|---------|-----|
| Gradle sync fails | Internet on; File → Invalidate Caches; ensure JDK 17 |
| `sdk.dir` missing | Open in Android Studio once, or copy `local.properties.example` → `local.properties` |
| No device | Device Manager → start an AVD (API 26+) |
| Banner: key missing | Add `XAI_API_KEY` to `local.properties`, Sync/Rebuild |
| Grok 401 / 403 | Invalid key at console.x.ai; rebuild so BuildConfig picks it up |
| Grok 429 | Rate limit — wait a minute, retry once |
| Model 404 | Set `XAI_MODEL=grok-3-mini` or `grok-2-1212` and rebuild |

## Tests

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

Unit suites: `DraftValidatorTest`, `PromptBuilderTest`, `TextDiffHelperTest`, `HistoryStoreTest`, `FakeRewriterServiceTest`.

Instrumented suites: `DraftActivityTest`, `CompareActivityTest`, `HistoryActivityTest`, `ToneCraftFlowTest`.

## Demo script (2 minutes)

1. Launch → tap **Awkward decline** example chip.
2. Confirm **Polite Decline** tone → **Rewrite**.
3. Toggle **Show changes**, **Copy**, **Share**, **Email**.
4. Open **History**, delete an item, tap **Undo**.
5. Share plain text from Notes/Chrome into ToneCraft (share target).

## Course checklist

| Requirement | Where |
|---|---|
| Multiple Activities + explicit Intents | Draft → Compare / History |
| Parcelable extras | `RewriteRequest`, `RewriteResult` |
| Implicit outgoing Intents | Share chooser, `ACTION_SENDTO` |
| Incoming share filter | `DraftActivity` `ACTION_SEND` + `PROCESS_TEXT` |
| Local persistence | `HistoryStore` |
| Unit tests | `src/test` |
| Espresso + espresso-intents | `src/androidTest` |
| Material UX | chips, slider, snackbars, dark theme toggle |
