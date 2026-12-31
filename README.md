<p align="center">
  <img src="docs/logo.svg" width="96" alt="GharKaHisab Logo" />
</p>

<h1 align="center">GharKaHisab</h1>

<p align="center">
  <strong>100% Offline Daily Household Service Ledger for Android</strong><br/>
  Zero login · Zero ads · Zero cloud sync · Zero <code>INTERNET</code> permission
</p>

---

## Screenshots

<p align="center">
  <img src="docs/showcase_banner.png" alt="GharKaHisab App Showcase" width="100%" />
</p>

<p align="center">
  <img src="docs/screen_onboarding.png" alt="Clean Onboarding Language Screen" width="240" />
  &nbsp;&nbsp;
  <img src="docs/screen_quick_entry.png" alt="Milk Smart Unit Entry Sheet" width="240" />
  &nbsp;&nbsp;
  <img src="docs/screen_services.png" alt="Services & Settings Screen" width="240" />
</p>

## What It Solves

Tracking daily household deliveries and monthly help (milk, newspaper, water cans, tiffin, maid, driver, laundry) on paper or memory makes mid-cycle rate changes, extra leaves, holidays, and partial payments confusing. **GharKaHisab** keeps everything clear, local, and fast on your phone.

## Key Features

- **Clean ₹0 Start:** New ledgers and new services start fresh from **today at ₹0** with no pre-filled bills or assumed prices.
- **3 Reusable Calculation Engines:**
  - **Quantity:** Daily/scheduled units × date-effective rate with automatic mid-cycle rate splits.
  - **Monthly:** Fixed salary with `free_leaves_per_month` and `CALENDAR_DAYS` or `FIXED_30` deduction basis.
  - **On-Demand:** Manual entries only (laundry, ironing, extras).
- **Smart Per-Service Units (Zero Keyboard Clutter):**
  - Milk uses only **`L`** and **`mL`** tap pills (`250 / 500 / 750 / 1000 mL` and `0.5 / 1 / 1.5 / 2 L`).
  - Newspaper uses whole **`copy`** counts; Water Can uses **`can / jar / bottle`**; Monthly services hide quantity completely.
- **On-Payment Cycle Settlement:**
  - Close any billing cycle whenever you pay (`Include today` or `Up to yesterday`).
  - Past settled cycles are locked read-only with Payment Mode (`Cash`, `UPI`, `Bank`, `Others`), optional offline Proof Photo, and carry-forward due / advance credit.
  - Safely reopen the last settled cycle if needed.
- **Offline Statements & Backup:**
  - On-demand perforated ticket PDF & PNG statements separating **SETTLED** and **IN PROGRESS** periods, plus scannable QR summary.
  - Full local JSON backup & restore with validation.
- **Privacy & Design:**
  - Tactile matte layered UI (Light / Dark / System), tabular numerals, 10 Indian languages, floating capsule dock + quick `+` orb, optional Biometric/PIN App Lock, home-screen widget, call-only vendor dial (`ACTION_DIAL`), adaptive hardware tier blur toggle, and independent haptics/sounds.
  - **Screenshots are never blocked** (no `FLAG_SECURE`).

## Offline vs. Online Notes

- **Strictly offline:** `android.permission.INTERNET` is **not declared** in the manifest. All data, receipts, proof photos, QR codes, and reminders stay on your device.
- **No messaging or UPI app switching:** No `smsto:` sender and no vendor UPI ID / external payment app redirects.
- **Note on `ACCESS_NETWORK_STATE`:** Included transitively by AndroidX WorkManager; without `INTERNET`, no network requests can be made.

## Download

Download the signed, R8-minified, **non-debuggable** Android APK from **[GitHub Releases](../../releases)**.

## Tech Stack

- Kotlin · Jetpack Compose · Material 3
- Room (SQLite) · DataStore Preferences · WorkManager
- AndroidX Biometric · ZXing QR · Android `PdfDocument`
- R8 Minification & Resource Shrinking (`isDebuggable = false`, V1/V2/V3 signed)

## Build Locally

```bash
./gradlew testDebugUnitTest assembleRelease --no-daemon
```

Release signing reads credentials externally from a gitignored `key.properties` file or environment variables (`KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`). Never commit `.jks`, `.keystore`, or `key.properties`.

## Testing Note

This release passed automated compilation, R8 minification, unit tests (`12/12`), `aapt2` non-debuggable verification, and `apksigner` signature checks. No secrets, APKs, or build caches are committed to `main`.
