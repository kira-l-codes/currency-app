# Decisions and notes

Short record of why things are the way they are. Add a line here when a decision is made.

## Web matches Android (decided 2026-11-23)
The web app should behave like the Android app. Android is the reference, but its bugs are not
copied. Correct numbers (metals conversion, stale crypto shown as live, count page) came before
visual parity. Rules and checks: `docs/CONTRACT.md`.

Choices made when parity work started:
- Restore replaces the saved count, and asks first if there are unsaved changes.
- Row order follows Android's fixed target list, with pinned rows first.
- The Count keypad is the smaller integer-only one.
- Banknote denominations should come from one shared file bundled into both apps (not done yet).

## One branch
Only `main`. Extra branches are merged and deleted. Keeps things simple. Merging to `main` deploys
the web app, so tests must be green first (CI enforces this).

## Stable daily-use version
The goal is a stable app to use and fix when something really breaks, not an open-ended stream of
features. Fix real bugs as they appear.

## This repository is a separate copy
`kira-l-codes/currency-app` was created on 2026-11-26 as a fork of the original
`lamahuissn-web/currency-app` (last commit there: 2026-11-23, `42b4e3e`). The original repository
belongs to an account we do not have access to, so we work in our own copy. All work since then is
here, and the live web app is served from here. The original is not updated.

## Parked: storage and restore redesign
`docs/STORAGE-RESTORE-DESIGN.md` proposes a versioned storage format, safe migration, multi-tab
write safety and a Restore flow. It is a proposal only. Nothing in it is implemented. Pick it up
only if storage problems show up in real use.

## Crypto: all 16 coins on the web (decided 2026-11-27)
The owner confirmed the web should list the same 16 coins as Android and asked for fixed icons.
- **Source: CoinGecko `simple/price`, no key.** It is the source Android already uses, so both builds
  quote the same numbers. One request prices all 16 coins, allows browser calls (CORS), and returns
  the time each coin was last updated (`include_last_updated_at`). Checked on 2026-11-27 against
  Coinbase's spot price for all 16 coins: every one within 0.5% (BTC 61,618 vs 61,604 USD).
- **Honest age.** A coin whose provider update is over an hour old reads "delayed". If the feed cannot
  be reached (offline, rate limit, bad reply) the last prices stay and read "cached". A coin the feed
  leaves out loses its price and shows a dash. Nothing is made up.
- **Icons.** The old badge printed the symbol (₿, Ξ). Devices without a font for ₿ drew an empty box.
  A coin badge is now a coloured disc with the ticker as text, which every device can draw. In
  amounts, a symbol the device cannot draw falls back to the ticker.
- **Free-tier limit.** CoinGecko's keyless tier is rate limited. One call per refresh keeps the app
  well inside it. A limit shows as "cached", not as a wrong price.
- **Not done:** coin charts. Android draws them from CoinGecko history. The web chart uses ECB data,
  which has no coins, so it says so instead of drawing a guess.

## Not verified on a real phone
Web pull-to-refresh, vibration, sound and the splash animation were written from the Android code
and covered by tests, but only a real phone can confirm them. Report anything odd.

## Known limits
- Rates are reference rates, not street or exchanger rates. Count has a manual rate per currency for
  that reason.
- Web and Android do not sync. Each stores its own data.
- "Exact money" is not promised: values round-trip as typed within the display precision, but this
  is not a decimal-exact engine.
- No license file yet.

## Optional manual LBP rate (decided 2026-11-27)
The owner asked for it after a friend pointed out that the street rate for the Lebanese pound differs
from the automatic reference rate. It is a switch, never forced: off by default, one number (LBP per
USD), shown clearly while on, kept apart from the automatic table so a refresh cannot overwrite it.
It changes only LBP. No other currency, saved count or saved table is touched.

## In-app updates on Android (decided 2026-11-28)
The owner did not want to go back to GitHub for every new version. Android cannot install an app
silently, so the app downloads the APK and opens the system install screen: one tap on Install, and a
one-time "Install unknown apps" switch for this app. The check is one request to the GitHub releases
API on every app open (and when you come back to it), at most once every 3 minutes, on by default with a switch (list menu, Updates). The download
must come from this repository's releases over https, match the size and SHA-256 GitHub reports, be
the same package with a higher version code and the same signing key. Alternatives rejected: a
PackageInstaller session (more code, still needs the tap), a Play Store listing, a self-hosted server.
Versions up to 1.9.5 have no updater, so 1.9.6 is installed by hand once; installed copies must be
1.9.3 or later, since earlier APKs used a key this repository does not have.

## Settings screen instead of a long menu (decided 2026-11-28)
The owner found the "..." menu cluttered: switches (Sound, Manual LBP) sat between commands (Sort,
Refresh, Restore) and every feature added a row. The menu now holds commands only. Switches and
one-time choices live on a Settings screen in groups: Sound, Lebanese pound rate, List, Updates.
Restore default list asks before it replaces the list. Web has the same menu and Settings sheet,
without the Updates group. Alternative rejected: a second nested menu, which only hides the pile.

## Update check on every open (decided 2026-11-28)
The owner opened the app after a release and saw nothing until he pressed Check now, because the check ran once a day. It now runs each time the app opens or comes to the front, with a 3 minute gap so quick reopening does not repeat the request. GitHub allows 60 unauthenticated requests an hour per address, far above this. A network failure shows nothing. The switch in Settings still turns it off.

## Update card returns on every open (decided 2026-11-28)
The owner wants to be reminded each time. "Later" hides the card only until the next app open or return, counted by the updater (a counter that changes on every resume), not for the rest of the process. The card stays out of the way while the Updates screen is open.

## Currency symbols on web (decided 2026-12-05)
Web and Android agree on every currency name and on most symbols. They differ on purpose in a few places. Web shows the ISO code where Android shows a symbol for CHF, CLP, COP, IDR, LKR, PKR and for 16 Arabic-script currencies (AED, BDT, BHD, DZD, IQD, IRR, JOD, KWD, LYD, MAD, OMR, QAR, SAR, SDG, TND, YER). The badge rule in CONTRACT.md keeps a three-letter code in place, and codes are clearer than Android's `$` for CLP, COP and ARS, which looks like the US dollar. Web also keeps its own spelling of a few symbols (ARS AR$, MXN MX$, GHS GH₵, SYP S£). The owner agreed to keep all of these (2026-12-05). `names.test.mjs` holds the list: a new difference fails the test until it is added there and here. Platinum and palladium exist on Android only; web has no feed for them yet, deferred.
