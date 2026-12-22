# Plan: fix the build + offline, user-defined exchange rates

## Context

The fork cannot build because `app/build.gradle` applies three Firebase build plugins for every variant, while the `google-services.json` they require is gitignored and was never committed. Firebase is not referenced anywhere in the app source, so it can be removed outright.

Rates are currently downloaded once a day from an online currency API into Room, for 147 currencies, and there is no settings screen. The goal (confirmed with you): **offline only** — the user enters the rates, the app supports MOP, CNY and TWD, and the defaults are 1 MOP = 0.8 CNY = 4 TWD.

## Part 1 — Build fix (build files only, no source changes)

- `app/build.gradle`: remove the `com.google.gms.google-services`, `com.google.firebase.crashlytics` and `com.google.firebase.firebase-perf` plugin ids and the `firebase-bom` / `firebase-*-ktx` dependencies.
- `build.gradle` (root): remove the three matching `classpath` entries and their comments.

## Part 2 — Offline, user-defined rates

### Data layer
- **New `currencies/data/models/OfflineRates.kt`** — single source of truth: base code `MOP`, `supportedCodes = [MOP, CNY, TWD]`, defaults `0.8f` (CNY per MOP) and `4f` (TWD per MOP), `isSupported(code)`, and a `toRates(cnyPerMop, twdPerMop)` factory that builds `Rates(Date(), Exchanges(MOP = 1f, CNY = …, TWD = …))`. The existing `Rates.convert` / `convertFloat` (`quantity / fromRate * toRate`) works unchanged because it is ratio-based; the pivot currency does not matter.
- **`PrepopulateRatesCallback.kt`**: seed the database on first launch with `OfflineRates.defaultRates()` instead of the 2022 asset snapshot; drop the asset reading and the `Context` dependency.
- **`RatesRepository.kt`**: remove `ratesAPI` and `syncRates()`; add `saveRates(cnyPerMop, twdPerMop)` (inserts on `ioDispatcher`); in `getCurrencies()` filter the asset list to `supportedCodes`.
- **`RatesDatabase`**: schema unchanged, version stays 6.

### Remove the now-dead online path
- Delete `currencies/data/api/ExchangeRatesAPI.kt`; remove the Retrofit/API providers and `jsonParser` from `di/RatesModule.kt`.
- `app/build.gradle`: remove `okhttp`, `retrofit` and `converter-kotlinx-serialization` (keep `kotlinx-serialization-json`, still used by the models and the asset file).
- `models/mapper.kt`: remove the now-unused `Currencies.toRates()` and `List<Currency>.toExchange()`; keep `DateSerializer`.
- `Rates.haveBeenRefreshedToday()` removed (unused).

### ViewModel
- `CurrenciesViewModel.kt`: replace `syncRates()` with `fun saveRates(cnyPerMop: Float, twdPerMop: Float)`.

### Settings UI
- **New `currencies/ExchangeRatesDialogFragment.kt`** — a `BottomSheetDialogFragment` (`@AndroidEntryPoint`, `by viewModels<CurrenciesViewModel>()`), styled like `CurrenciesListDialogFragment` (CoordinatorLayout root with `bg_rounded_dialog` + `bottom_sheet_behavior`, `ModeHeader` title).
- **New `res/layout/fragment_exchange_rates_dialog.xml`**: a short hint line ("1 MOP equals"), then one row per currency using the existing `CurrencyFlag` style + `ImageView.loadFlag` (`others/Utils.kt`): MOP shows a fixed **1**, CNY and TWD have `TextInputLayout` + `TextInputEditText` (`numberDecimal`, digits and dot only). Buttons: **Reset to defaults** (fills 0.8 and 4 into the fields) and **Save**.
- Behaviour: fields are prefilled from the first `vm.rates` emission; Save requires each field to parse to a number > 0 (comma accepted as decimal separator), otherwise the field shows an error (`TextInputLayout.error`) and nothing is saved; on Save it calls `vm.saveRates(...)` and dismisses. The sheet opens expanded with `adjustResize` so the keyboard does not cover the fields.
- Because Room's `getLatestRates()` flow is what `CurrencyFragment`, `OcrCaptureActivity` (and through it the `currency_conversion_rate_AR` preference read by `OcrGraphic`) already observe, conversions on the list and in the camera overlay update automatically — no changes to their conversion code.

### Entry point
- `res/menu/menu_bottom_app_bar.xml`: uncomment the settings item (id renamed to `navigation_settings`, icon `ic_twotone_white_settings`, title `menu_settings` — both already exist).
- `MainActivity.onOptionsItemSelected`: show `ExchangeRatesDialogFragment` for that item.

### Default currencies in the existing screens
- `CurrencyFragment.kt`: slot defaults become `MOP`, `CNY`, `TWD` (was EUR/USD/JPY); stored codes that are not supported fall back to the default; remove the `onResume` sync and `setUpNetworkChangeListener()`. While editing `setPreferredCurrencies()`, replace the repeated `activeCurCodes.add(...)` with a clear-then-fill so the list no longer grows on each call.
- `OcrCaptureActivity.kt`: from/to come from the detected network country and device locale only when supported, otherwise `MOP` / `CNY`; `locateFromCurrency()` only applies a supported detected currency; remove the network listener and `syncRates()` from `onResume`.

### Resources and tests
- `res/values/strings.xml`: add `exchange_rates_title`, `exchange_rates_base_hint`, `exchange_rate_invalid`, `exchange_rates_reset`, `exchange_rates_save` under a new `<!-- Exchange rates -->` header.
- `app/build.gradle`: add `testImplementation 'junit:junit:4.13.2'` (test scope only; the project's unit tests currently have no JUnit dependency). New `OfflineRatesTest.kt` checks the defaults through the real `Rates.convertFloat`: 100 MOP → 80 CNY and 400 TWD, 1 CNY → 5 TWD, 1 TWD → 0.25 MOP.

### Project notes (per your AGENTS.md)
- Create `.agent/memory/project.md` (build setup, offline-rate design, the decision confirmed on 2026-12-22) and `.agent/logs/2026-12-22.md` (work log). No secrets recorded.

## Not changing
- Ads (Unity Ads / UMP) and their permissions. `exploratu.ads.unityGameId` is empty, so no ad loads and the app simply proceeds without one.
- Currency names/symbols in `assets/currencyInfo.json` (Pataca "P", Yuan Renminbi "¥", New Taiwan Dollar "$").
- The camera overlay rounding code in `OcrGraphic`.

## Validation
1. `gradlew.bat :app:assembleDebug` — confirms the google-services failure is gone and everything compiles.
2. `gradlew.bat :app:testDebugUnitTest` — runs the new rate test.
3. If a device or emulator is connected: `gradlew.bat :app:installDebug`, then on the device check: main screen shows MOP / CNY / TWD with 1 → 0.8 → 4; gear icon opens the sheet; changing CNY to 1 and saving updates the list conversions and the "Rates updated at" line; entering 0 or blank shows an error; AR mode overlay converts with the saved rate.

## Assumptions and remaining risks
- MOP is the fixed base (1); only CNY and TWD are editable, per your 1 : 0.8 : 4 (MOP : CNY : NT).
- The picker lists the three currencies sorted by code (CNY, MOP, TWD), as it does today for all currencies.
- The Room version is not bumped, so an install upgraded from the old online build would keep its last downloaded rates until the user presses Save; fresh installs get the 1 : 0.8 : 4 defaults on first launch.
- Nothing is committed; you review the diff first.