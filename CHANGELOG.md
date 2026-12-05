# Changelog

Web version numbers are the ones shown in the app. Android is untouched on 2026-11-26.

## 2026-12-05 — web 2.8 (three names, and a test that keeps the tables together)

- **Names with their accents.** Web now spells Icelandic Króna, Polish Złoty and Vietnamese Đồng the way Android does.
- **A test compares the two tables.** `names.test.mjs` reads `Currencies.kt` and the web table and fails if a name or symbol drifts, apart from a short list of differences kept on purpose (see DECISIONS.md). Platinum and palladium are Android only, also listed.
- Web only. Android is untouched. Web cache v28.

## 2026-11-28 — Android 1.9.9 (the update card comes back)

- **The update card comes back.** "Later" now hides the card only until the next time you open the app or come back to it. While a newer version exists, the card shows on every open.
- Android only. Android versionCode 29.

## 2026-11-28 — Android 1.9.8 (updates show when you open the app)

- **Updates show up when you open the app.** The check now runs every time the app opens (or you come back to it), not once a day, so the "Version X is available" card appears on its own. It waits at least 3 minutes between checks, and says nothing if the network is down. The automatic-check switch in Settings still turns it off.
- Android only. Android versionCode 28.

## 2026-11-28 — web 2.7 and Android 1.9.7 (a Settings screen, a lighter menu)

- **Settings.** The "..." menu had grown into one pile of switches and commands. It now holds only quick actions (Reorder currencies, Sort A to Z, Sort by value, Refresh rates) and a Settings row.
- Settings has four groups: Sound (a switch), Lebanese pound rate (a Manual LBP rate switch; when on, a row with the rate, tap to change it), List (Restore default list, now asks first), and Updates (automatic checks, Check now, current version).
- Switching Manual LBP on asks for the rate; switching it off goes back to the automatic one. Nothing else changed in how the rate works.
- The web app gets the same split. It has no Updates group: it updates by reloading. Android only: the update card and the Updates sheet stay as they were.
- Android versionCode 27, web cache v27.

## 2026-11-28 — Android 1.9.6 (update from inside the app)

- **In-app updates.** Once a day, when the app opens, it asks GitHub whether a newer release exists. If so, a card appears above the bottom nav ("Version X is available", Update, Later), and the list menu has an Updates sheet with release notes, "Download and install", a switch for automatic checks (on by default) and "Check now".
- The download shows a progress bar and can be cancelled. It is checked (size, SHA-256 from GitHub, package name, newer version, same signing key) before Android's own install screen opens, where one tap on Install finishes it.
- The first time, Android asks to allow "Install unknown apps" for this app. One switch, once.
- New permission: install packages. Internet was already used for rates. The update check and download are the only new requests, to GitHub.
- Android only. The web app updates by reloading. Versions up to 1.9.5 have no updater: install 1.9.6 by hand once.
- Tests: new `UpdateTest` (versions, release parsing, refused URLs, once-a-day, text). Android versionCode 26.

## 2026-11-27 — web 2.6 and Android 1.9.5 (optional manual LBP rate)

- **Manual LBP rate, optional.** In the list menu, "Manual LBP rate" takes the number of LBP per 1 USD
  as people trade it (for example 90,000). While it is on, every LBP figure uses it (list, Count) and
  the status line says "LBP manual 90,000". "Back to automatic LBP rate" turns it off. It is saved on
  the device, a refresh does not overwrite it, and the saved automatic table and saved counts are
  never changed. Only LBP is affected.
- Tests: new `lbp-manual.test.mjs` (web 99/99) and `LbpManualTest` (Android). Android versionCode 25.
- Service worker cache bumped to v26.

## 2026-11-27 — Android 1.9.4 (coin icons)

- **Crypto icons fixed on Android.** Coins showed a lone letter placeholder. Each coin is now a coloured
  disc with its ticker, the same as the web badges. New `CryptoBadge` rules with unit tests.
- Signed with the repo release key. Install by updating over 1.9.3 from the first fork build (versionCode 24).

## 2026-11-27 — web 2.5 (all 16 coins, icon fix)

- **16 crypto coins on the web**, the same list and names as Android: BTC, ETH, USDT, USDC, BNB, SOL,
  XRP, ADA, DOGE, TRX, TON, LINK, DOT, LTC, BCH, XLM. Priced from CoinGecko (no key), one request.
- **Crypto icons fixed.** The ₿ symbol drew an empty box on some browsers. Coin badges are now a
  coloured disc with the ticker, in every list.
- **Honest age for coins.** "cached" when the feed could not be reached, "delayed" when the provider
  price is over an hour old. A coin with no price shows a dash.
- Add Currency's Crypto tab lists all 16. Service worker cache bumped to v25.
- Tests: new `crypto.test.mjs` (7 cases). Web suite 95/95.

## 2026-11-26 — web 2.2 to 2.4 (web parity with Android)

All checked in CI. Final state: web 89/89 tests, JVM 142 tests, 0 failures.

### Web 2.4 — live QA fixes
Found by running the live site in a real Chrome with real clicks and drags.
- Reorder moved only one row per drag. Now moves as far as you drag.
- The old page kept showing after an update (service worker cache). Fixed.
- The Set button in Count was clipped on small screens. Fixed.
- The Close button on the metals sheet is fixed.
- Duplicate clear button in the currency search is removed.

### Web 2.2 — second batch
- **Metals sheet.** Tapping gold or silver opens the sheet (ounce price, LIVE / DELAYED / OFFLINE
  badge, gram at 24/22/21/18k, gold pound, silver gram) instead of putting a value into the converter.
  Matches Android's `MetalsSheet`. The age text refreshes every 15 s while open.
- **Swipe.** Right pins, left deletes, with a vibration. The base row does not swipe.
- **Reorder.** Menu opens reorder mode with a Done pill.
- **Add Currency screen.** Search, Fiat / Crypto / Metal tabs, letter sections and A–Z scrubber.
- **Chart pair picker.** Lists the base and the rows, with a tick on the selected pair.
- **Sound, vibration, splash** (splash once per launch). Pull-to-refresh with a thin progress bar.
- **Safety.** A saved count for a denomination Android lacks (EUR 500, AED 1000) still shows and
  counts in rows, totals and the note count.
- **Pin order.** Pinned rows first, in pin order, as on Android.

### Web — first batch
- Metal price freshness is tracked per metal.
- Hiding a currency in Count no longer wipes its quantities.
- The Count keypad matches Android (integer-only quantities).
- Banknote denominations for 20 currencies, default list, currency list and Sort menu now match
  Android, checked by tests that read the Kotlin source.

### Docs and tooling
- `docs/CONTRACT.md` updated with section 11 for the screens above.
- New tests: `screens.dom.test.mjs`, `parity.dom.test.mjs`.

## 2026-11-23 — parity phase closed
- Web and Android aligned on keypad, evaluation, money formatting, stored-state versioning, metals
  rules and feed states (`docs/CONTRACT.md`). Web 1.9, 57 web tests and 142 JVM tests green.
- Android candidate APK 1.9.3 adopted for daily use.
- Storage / Restore redesign written up but parked (`docs/STORAGE-RESTORE-DESIGN.md`).

## Earlier
- 2026-11-06: repository created (`lamahuissn-web/currency-app`) with the Android app and the first web build.
