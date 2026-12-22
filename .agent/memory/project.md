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

## Conventions and pitfalls

- UI strings live only in `res/values/strings.xml` (English only, no locale folders); keys are
  snake_case with section comments. Flags are PNGs in `assets/flags/<CODE>.png`; currency
  names/signs come from `assets/currencyInfo.json` (MOP "P", CNY "¥/元", TWD "$").
- Preferences are plain `activity.getPreferences(...)` (separate file per Activity):
  `CurrencyFragment` owns `currency_code_0|1|2`, `OcrCaptureActivity` owns
  `currency_code_from|to`, `currency_to_symbol` and `currency_conversion_rate_AR` (the last
  two are the bridge to `OcrGraphic`, which draws over the camera preview).
- Pitfall: `OcrCaptureActivity.makeConversions()` reads `activeCurCodes[1]` while loading
  index 0, so both entries must exist in `activeCurCodes` before `loadCurrencyTo` is called.
- There is no ktlint/detekt/spotless or `.editorconfig`; style is 4-space indent, official
  Kotlin style, sparse comments.
