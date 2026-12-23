# Project memory — price-hover (package `xyz.izadi.exploratu`)

Fork of the open-source "Exploratu" app (camera + OCR price-tag currency converter).
Android, Kotlin, single `:app` module, XML Views + ViewBinding (no Compose), Material
Components 2 (material 1.12.0), Hilt + KSP, Room, Groovy DSL Gradle without a version catalog.

## Building and running

- `gradlew.bat :app:assembleDebug` builds the debug APK; `:app:testDebugUnitTest` runs the
  unit tests (`app/src/test`). JUnit 4 is the only unit-test dependency.
- **JDK for command-line builds:** the machine's default `JAVA_HOME` is JDK 25, which Gradle
  8.8 cannot run on. Use Android Studio's bundled JDK 21 instead:
  `JAVA_HOME="C:/Program Files/Android/Android Studio/jbr" ./gradlew.bat :app:assembleDebug`
  (Android Studio itself already uses that JDK.)
- **Firebase (removed 2026-12-22):** the upstream repo applied the `google-services`,
  `firebase-crashlytics` and `firebase-perf` Gradle plugins unconditionally, but
  `google-services.json` is gitignored and was never committed, so every fork failed with
  "File google-services.json is missing". Firebase was not used anywhere in the app source,
  so the plugins and dependencies were removed. To bring it back: create a Firebase project,
  add its `google-services.json` to `app/`, and re-add the plugins/dependencies.
- **Ads:** Unity Ads + UMP (GDPR) are still wired in. `exploratu.ads.unityGameId` is empty in
  `gradle.properties`, so no ad ever loads and `CurrenciesViewModel.showAd` just runs its
  continuation. That is expected, not a bug.

## Release workflow (added 2026-12-23)

- `.github/workflows/release.yml` runs on every push to `main`: `assembleRelease`, signed,
  published with `gh release create` as tag `vYYYY.MM.DD-buildN`, title `YYYY.MM.DD (buildN)`
  (naming requested by the user), APK `price-hover-YYYY.MM.DD-buildN.apk`. N is the number of
  releases of that day plus one, counted through `gh api`; the date is taken in `Asia/Macau`
  because the runner clock is UTC. `concurrency` keeps runs one at a time, so two quick pushes
  get different numbers. The tag is created on the commit that was built (`--target`). It can
  also be started by hand (`workflow_dispatch`).
- `app/build.gradle` signs the release build only when `KEYSTORE_FILE` is set (with
  `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`); without it the release APK stays unsigned
  (`app-release-unsigned.apk`), as before. The workflow decodes the `KEYSTORE_BASE64`
  repository secret into the runner temp dir and stops with a pointer to the README when it
  is missing. `-PappVersionName="..."` sets `versionName` (local builds keep "1.3.0");
  `versionCode` stays 18 on purpose, so sideloaded builds can replace each other either way.
- Which keystore goes into the secrets is the user's choice (setup steps: README.md,
  "Releases"). The Android Studio debug keystore (alias `androiddebugkey`, password
  `android`) lets CI releases and Android Studio installs replace each other without
  uninstalling; a keystore of its own needs one uninstall.
- Runner facts (runner-images README, 2026-12-23): `ubuntu-latest` is 26.04 with JDK 25 as
  the default, which Gradle 8.8 cannot run on, so the workflow installs Temurin 17 (also the
  project's toolchain; builds the project, verified locally). Its Android SDK has build-tools
  34.0.0 and android-34 preinstalled, so there is no SDK setup step.
- `gradlew` is committed without the executable bit (mode 100644): on Linux call it as
  `bash gradlew`.
- Keystores: the debug keystore and `keytool`'s default (PKCS12) have one password;
  `keytool -genkeypair` silently ignores a different `-keypass`, and signing then fails at
  `packageRelease` with "Given final block not properly padded".
- Testing a workflow from the CLI: no `gh`, `actionlint`, `shellcheck` or PyYAML on the
  machine. `actionlint` can be downloaded into a temp dir (verify the published checksum);
  its shellcheck rule stays off. The `run:` blocks can be extracted with awk and executed in
  Git Bash with a stub `gh` on `PATH`, a throwaway keystore and `JAVA_HOME` = Adoptium JDK 17.
  Git Bash does not resolve `TZ=Asia/Macau` (falls back to GMT); use `TZ=HKT-8` locally.
- The fork had no workflows before 2026-12-23, and GitHub disables Actions on forks until the
  owner enables them on the Actions tab.

## Exchange rates (user-confirmed decision, 2026-12-22)

- The app is **offline only**. Rates are entered by the user; nothing is downloaded.
  (The previous daily download from the fawazahmed0 currency API, Retrofit, OkHttp and the
  147-currency picker were removed on purpose. The user chose offline-only over an
  online/offline switch.)
- Base currency is **MOP** (always 1). Supported currencies are **MOP, CNY, TWD** with the
  defaults 1 MOP = **0.8** CNY = **4** TWD.
- Single source of truth: `currencies/data/models/OfflineRates.kt` (`supportedCodes`,
  `BASE_CODE`, default rates, `isSupported`, `supportedOrDefault`, `toRates`). To support
  another currency, add its code to `supportedCodes` and give it a field in
  `ExchangeRatesDialogFragment` + `RatesRepository.saveRates`.
- Rates are stored as a `Rates` row in Room (`rates.db`, table read via
  `RatesDao.getLatestRates()`), the same flow the converter list and the camera overlay
  already observe — so saved rates propagate without any extra wiring. Each save inserts a
  new row with the save time; the newest row wins.
- Values are "units of that currency per 1 MOP". `Rates.convert`/`convertFloat` are
  ratio-based, so the pivot currency does not matter to them.
- `Exchanges` still has ~160 fields defaulting to `1f`. Currencies outside `supportedCodes`
  therefore convert 1:1 if they ever reach the UI — that is why every entry point
  (`CurrencyFragment`, `OcrCaptureActivity`) sanitizes stored/detected codes with
  `OfflineRates.supportedOrDefault`, and the picker list is filtered in
  `RatesRepository.getCurrencies()`.
- The Room schema is unchanged (version 6, destructive migration fallback). The DB is seeded
  with the defaults on first launch by `PrepopulateRatesCallback` (only on `onCreate`, so an
  install upgraded from the old online build keeps its last downloaded rates until the user
  presses Save in the Exchange rates sheet).

## Camera overlay (rewritten 2026-12-23 after the user called it unusable)

The user's complaints were: labels jumped around ("亂飛"), looked inaccurate, an unexplained
"P" in front of every number, and labels drawn beside/over the prices instead of above them.
Everything lives in `currencies/camera/` and is pure Kotlin except the drawing:

- `OcrAnalyzer` → `PriceParser` (which text is a price) → `PriceTracker` (follows prices
  across frames) → `GraphicOverlay.showPrices` → `LabelPlacer` (where each label goes) →
  `LabelStyle` (how it looks).
- **Track by position, never by value**: the old code matched a new detection to an existing
  label by its number, so repeated shelf prices ("168" three times) shared one label that
  jumped between them. `PriceTracker`: a price shows after 2 frames, a different value needs
  2 consecutive frames to replace it, it stays 1500 ms after it stops being read (three
  frames), positions are followed halfway per frame.
- **Frame rate (user decision 2026-12-23)**: one frame is analyzed every 500 ms
  (`OcrAnalyzer.LOOK_EVERY_MS`); at the natural rate the labels "kept flickering". Labels
  glide to a new place over 400 ms (`OcrGraphic.MOVE_DURATION_MS`). If the interval changes,
  change the keep-alive and the glide with it.
- **Coordinates**: ML Kit boxes are in the *upright* frame (buffer w/h swapped for 90°/270°).
  `PreviewView` uses FILL_CENTER (scale up, crop the sides), so `FillCenterTransform` does the
  same; the old code stretched the frame to the view, which drifted. Pinch-zoom only zooms the
  preview, **not** the analysis frames, so the zoom ratio is observed and undone in the
  transform.
- **Labels**: drawn as a text-sized dark shape with a pointer, above the price (`LabelPlacer`:
  below when above is off-screen or hides another price; slides sideways when both sides are
  taken). A price that is entirely outside the visible view (e.g. cropped away by zooming)
  gets no label (`LabelPlacer.isOnScreen`). The old `priceTag_material*.png` bitmaps were
  deleted.
- `PriceLabel` text = the converted amount alone with at most 2 decimals (the old code rounded
  to 1). The user explicitly does **not** want a currency sign in the camera labels
  ("MOP$99" was rejected on 2026-12-23); the target currency is shown in the bottom bar.
- `PriceParser` rejects numbers glued to a unit (500ml, 10%), single digits and > 7 digits, and
  strips a currency prefix ($, NT$) which the old code silently dropped.
- Preferences are still per Activity; `OcrGraphic` no longer reads them — the overlay gets a
  `priceText` lambda from `OcrCaptureActivity`.
- Known quirk: `Int.dp` in `others/Utils.kt` divides by the density instead of multiplying; it
  is unused now, don't rely on it.
- **On-device testing from the CLI** (Realme RMX3700, Android 16): the first install of an
  androidTest APK shows an OPlus "install guide" prompt that the user must confirm, otherwise
  `connectedDebugAndroidTest` hangs for minutes and fails. Ask the user to watch for it; after
  that, updates of `xyz.izadi.exploratu.test` install without a prompt. Use
  `-Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true` so the helper stays.
- **Seeing the labels without a real shelf**: a temporary instrumented test that draws
  `GraphicOverlay` onto a `Bitmap` over a synthetic shelf and logs the PNG as base64 chunks
  (`Log.i` lines of 3000 chars) works well; decode from `adb logcat -d -s <tag>` right after
  the run (the ring buffer evicts the chunks within minutes) and read the file under a new
  name each time (the same path shows a cached picture). Build views with
  `GraphicOverlay(context, null)`: a fake `AttributeSet` from `Xml.asAttributeSet` throws
  `XmlPullAttributes cannot be cast to XmlBlock$Parser` on Android 16. The test is not kept in
  the repo; `installDebug` of the app itself needs no prompt. Android Studio deploys its own
  arm64-only APK (`TEST_ONLY` flag), which is not byte-identical to
  `app/build/outputs/apk/debug/app-debug.apk`.

## Conventions and pitfalls

- UI strings live only in `res/values/strings.xml` (English only, no locale folders); keys are
  snake_case with section comments. Flags are PNGs in `assets/flags/<CODE>.png`; currency
  names/signs come from `assets/currencyInfo.json` (changed 2026-12-23 at the user's request:
  MOP "MOP$", CNY "¥/元", TWD "NT$" — the old MOP sign "P" confused the user in the camera overlay).
- Preferences are plain `activity.getPreferences(...)` (separate file per Activity):
  `CurrencyFragment` owns `currency_code_0|1|2`, `OcrCaptureActivity` owns
  `currency_code_from|to`, `currency_to_symbol` and `currency_conversion_rate_AR` (the last
  two are the bridge to `OcrGraphic`, which draws over the camera preview).
- Pitfall: `OcrCaptureActivity.makeConversions()` reads `activeCurCodes[1]` while loading
  index 0, so both entries must exist in `activeCurCodes` before `loadCurrencyTo` is called.
- There is no ktlint/detekt/spotless or `.editorconfig`; style is 4-space indent, official
  Kotlin style, sparse comments.
