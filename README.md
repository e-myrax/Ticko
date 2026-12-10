<div align="center">

# Ticko — Hands-Free Solana Voice & AI Trading Terminal
### *(CoinGecko VoiceTrader — Solana Seeker Edition)*

**Say *"Hello"* or *"Ticko"* to research live CoinGecko Solana markets, verify pool safety against rug-pulls, converse with Gemini + CoinGecko MCP, and sign Jupiter swaps biometrically via Solana Mobile Wallet Adapter.**

[![Platform](https://img.shields.io/badge/Platform-Android%20%7C%20Solana%20Seeker-14F195?style=for-the-badge&logo=android&logoColor=black)](https://solanamobile.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4%20%7C%20Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![CoinGecko](https://img.shields.io/badge/Data-CoinGecko%20API%20%2B%20MCP-65B72A?style=for-the-badge&logo=coingecko&logoColor=white)](https://www.coingecko.com/en/api)
[![Solana MWA](https://img.shields.io/badge/Solana-MWA%202.2%20%2B%20Seed%20Vault-9945FF?style=for-the-badge&logo=solana&logoColor=white)](https://docs.solanamobile.com/)

### Download, Repository & Submission Links

| Resource | Link |
| :--- | :--- |
| **Public GitHub Repository** | [`https://github.com/e-myrax/Ticko`](https://github.com/e-myrax/Ticko) |
| **Installable APK (GitHub Release)** | [**Download `Ticko-debug.apk`**](https://github.com/e-myrax/Ticko/releases/latest/download/Ticko-debug.apk) *(auto-published on push via [GitHub Releases](https://github.com/e-myrax/Ticko/releases))* |
| **Android App Bundle (AAB Release)** | [**Download `Ticko-debug.aab`**](https://github.com/e-myrax/Ticko/releases/latest/download/Ticko-debug.aab) *(generated alongside the APK on every release)* |
| **Release Build Status (Actions)** | [**View APK Release Workflow**](https://github.com/e-myrax/Ticko/actions/workflows/release-apk.yml) *(builds, tests & publishes `v1.0.0` automatically on push to `main`)* |
| **3-Minute Demo Video** | [**Watch Walkthrough Video (YouTube / Loom / X)**](https://your-demo-video-link-here) |
| **Live AI Studio Preview** | [**Launch Preview in Google AI Studio**](https://ais-pre-mjpcqgdczxsgd5u3jos7td-222627781775.europe-west1.run.app) |

> **Why GitHub Releases?** Android builds (`~52 MB` universal APK / `~35 MB` AAB) exceed GitHub's recommended branch blob threshold and `app/build/` is gitignored. Every push to `main` automatically runs [`.github/workflows/release-apk.yml`](.github/workflows/release-apk.yml) to execute unit/Robolectric UI tests and publish signed, installable `Ticko-debug.apk` & `Ticko-debug.aab` assets to [**GitHub Releases**](https://github.com/e-myrax/Ticko/releases).

</div>

---

## 1. Problems We Solve & Why Every Feature Comes First (Real-World Impact)

Mobile crypto trading is broken by **friction, blind signing, and fragmented apps**. On a phone, discovering a trending Solana token, checking whether its pool is a rug-pull, calculating risk, setting alerts, and executing a swap on Jupiter requires bouncing across 4–5 browser tabs and tiny forms. **Ticko** turns the entire Solana discovery-to-execution loop into a **voice-first, safety-first native Seeker experience**.

Below is the **impact-first rationale** for every core capability inside Ticko—showing the concrete user pain point, why that capability sits at the top of the product stack, and the measurable user impact:

| Priority & Feature | Problem Solved | Why It Must Be First-Class | Tangible User & Ecosystem Impact |
| :--- | :--- | :--- | :--- |
| **1. Portfolio-First Mainnet Home (`$0.00 USDC` -> Live SOL)** | Users want a familiar stock-manager portfolio cockpit immediately on launch rather than hidden balance menus. | Launches directly to **Home** showing `$0.00 USDC`, `Connect Wallet`, `Deposit`, and `Withdraw`; upon MWA connection it converts live Solana Mainnet SOL holdings into real-time USDC value via CoinGecko. | **Instant asset clarity & action:** One tap connects Seed Vault, Phantom, Solflare, or Fake Wallet and unlocks QR deposits, MWA Mainnet SOL withdrawals, and live AI voice trading on the same screen. |
| **2. Continuous Wake Word (`"Hello"` / `"Ticko"`) & Voice Orb** | Typing contract addresses and dollar sizes on a moving phone is slow, error-prone, and unnatural for quick market reactions. | Voice cannot sit buried behind menus. Saying *"Hello"* or *"Ticko, buy $25 of SOL"* anywhere post-connect triggers instant parsing + Gemini TTS response. | **Sub-second hands-free execution:** Cuts mobile trade staging from ~12 taps across apps down to a single natural sentence paired with Apple-style glass audio chimes and subtle haptics. |
| **3. Pre-Trade Rug-Pull & Liquidity Risk Shield** | Retail traders lose capital to spoofed tickers, fake mints, shallow DEX pools (<$25K reserves), and hidden price impact. | Intelligence without safety leads to faster losses. Every quote, carousel item, radar card, and detail sheet computes risk *before* the user sees the Sign button. | **Built-in capital preservation:** Live CoinGecko pool reserves (`reserve_in_usd`), 1h transaction velocity, 24h spike checks, and Jupiter impact automatically badge tokens as **SAFE / CAUTION / HIGH RISK**. |
| **4. Configurable `BiometricPrompt` + StrongBox Guardrails** | A noisy mic pickup or accidental swipe on mobile could sign an unintended swap. | Speed must never sacrifice custody safety. Every trade size, max slippage ceiling, liquidity floor, and biometric threshold lives in hardware-backed storage. | **Seeker-grade custody confidence:** Trades at or above the user's configured USD threshold require `BiometricPrompt` authentication + optional 3-second Shake-to-Cancel physics before MWA signing. |
| **5. Tradeable Analysis Carousel & Whale Momentum Radar** | Standard token lists show stale 24h prices, hiding where actual 1-hour on-chain Solana flow is rotating. | Users need immediate context on what is *both* moving on-chain and safe to swap right now. | **Actionable signal over noise:** Scores CoinGecko 1h Solana trending pools by volume-to-liquidity turnover and tx density while putting 60m OHLCV sparklines, AI analysis, and `$10` quick swaps in a single swipeable deck. |
| **6. Smart Voice DCA, Take-Profit & One-Tap Alert Swaps** | Traders miss dip entries and profit exits while asleep or busy at work. | Passive mobile wallets shouldn't stop protecting users when the screen turns off. | **Automated discipline:** Voice commands (*"Alert me if SOL hits 200"*, *"Set weekly $25 DCA into SOL"*) run in Room + WorkManager + 15s foreground loops, firing push notifications with **One-Tap Swap** deep links. |
| **7. Voice-Guided Portfolio Health Rebalancer** | On-chain users accumulate fragmented SPL positions without seeing concentration risk or real USD drift. | Personalized AI trading must know what the user *already holds* on Solana Mainnet. | **Live wealth clarity:** Queries real Mainnet SOL & SPL balances, prices them via CoinGecko, calculates a portfolio health ring, and stages 1-tap rebalance swaps. |
| **8. Zero-Key APK Security + Seeker Hardware Suite** | Hardcoding API keys inside an Android APK lets anyone decompile and steal credentials. | Clean security architecture protects both the developer's quota and hackathon eligibility. | **Extract-proof & native-first:** Zero CoinGecko keys ship in the APK (clean public endpoints + configurable `COINGECKO_PROXY_URL`), while CameraX QR, NFC HCE, Quick Settings Tile, PiP, and Glance Widget deliver true mobile utility. |

---

## 2. How CoinGecko API & CoinGecko MCP Drive Ticko

CoinGecko is the **real-time financial brain** behind every screen, guardrail, voice response, and swap quote in Ticko—never mocked or static:

| CoinGecko Surface / Endpoint | Role in Ticko |
| :--- | :--- |
| **`GET /api/v3/simple/price`** | Live USD prices, 24h % changes, and 24h volumes for core Solana assets (`SOL`, `USDC`, `BONK`, `JUP`, `JTO`, `WIF`, `PYTH`, `RENDER`, `HNT`, `RAY`, `POPCAT`). |
| **`GET /api/v3/onchain/simple/networks/solana/token_price/{addresses}`** | Multi-mint real-time pricing used by the 15-second alert watcher loop, DCA/Take-Profit evaluator, and On-Chain Portfolio Health Rebalancer. |
| **`GET /api/v3/onchain/networks/solana/trending_pools?include=base_token,quote_token,dex&duration=1h`** | Feeds the Home **Tradeable Analysis Carousel**, the **Whale & Trending Pool Momentum Radar** (`MarketsAndMcpScreen`), and the **Jetpack Glance Home Widget**. |
| **`GET /api/v3/onchain/networks/solana/tokens/{address}` & `.../pools`** | Anti-spoofing SPL mint verification, decimal lookup, DEX pool selection, and `reserve_in_usd` liquidity inspection for the **Rug-Pull Shield**. |
| **`GET /api/v3/onchain/search/pools?network=solana`** | Long-tail Solana ticker & contract resolution for voice/chat queries. |
| **`GET /api/v3/onchain/networks/solana/pools/{pool}/ohlcv/minute?limit=60`** | 60-minute candlesticks driving carousel sparklines, swap preview curves, and touch-scrubbable interactive charts in `TokenDetailScreen`. |
| **`GET /api/v3/coins/categories` & `GET /api/v3/coins/markets`** | Live sector intelligence (**DePIN**, **AI Agents**, **Solana Meme**) for instant market briefings. |
| **CoinGecko Remote MCP (`https://mcp.api.coingecko.com/mcp`)** | Streamable HTTP JSON-RPC 2.0 client (`initialize`, `tools/list`, `tools/call`) wired into **Gemini AI** and **Markets MCP Explorer** for multi-step voice & chat synthesis. |

### Zero-Key Security & Universal Attribution
- **No API Keys in the APK:** `.env.example`, `BuildConfig`, and `Ticko-debug.apk` contain **zero CoinGecko API keys**. Requests default cleanly to CoinGecko's public REST v3 and Remote MCP endpoints, with an optional non-secret `COINGECKO_PROXY_URL` (`BuildConfig.COINGECKO_PROXY_URL`) so deployments can route through a private reverse proxy without exposing keys in client binaries.
- **Explicit CoinGecko Attribution:** Every surface displaying market data includes a visible **"Powered by CoinGecko API"** / **"Data by CoinGecko"** attribution badge (`CoinGeckoAttributionBadge` across `WalletConnectGateScreen`, `HomeHubScreen`, `MarketsAndMcpScreen`, `TokenDetailScreen`, `ExecutionBottomSheet`, `ActivityDrawerScreen`, notifications, and the Glance Widget).

---

## 3. How Solana Mobile & Seeker Hardware Power Ticko

Ticko is engineered natively in Kotlin & Jetpack Compose for **Solana Seeker** and any MWA-compatible Android device:

- **Solana Mobile Wallet Adapter 2.2 (`SolanaWalletManager.kt`)**:
  - Uses `com.solanamobile:mobile-wallet-adapter-clientlib-ktx:2.2.0-agp9-beta1` targeting `Solana.Mainnet`.
  - Connects seamlessly to **Seeker Seed Vault**, **Phantom**, **Solflare**, **Backpack**, or the **Solana Mobile Fake Wallet** via `walletAdapter.transact(sender)`.
  - Persists MWA auth tokens safely via `SecurityEnclaveManager` and executes real `signAndSendTransactions(...)` on serialized Jupiter `VersionedTransaction` payloads, followed by on-chain confirmation checks (`getSignatureStatuses`) and detached message signing (`signMessagesDetached`).
- **Solana Mainnet RPC Telemetry (`SolanaRpcClient.kt`)**:
  - Live `getBalance` SOL lookups, Token-2022 `getTokenAccountsByOwner` **Seeker Genesis Token** verification (unlocking the 3D Seeker Genesis Crown badge), and SPL `TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA` holdings parsing for real portfolio valuation.
- **Jupiter Swap Routing (`JupiterApiService.kt`)**:
  - Quotes optimal Solana routes (`GET /quote`) with StrongBox slippage guardrails and builds serialized swap transactions (`POST /swap`, with fallback to `lite-api.jup.ag/swap/v1/`).
- **Full Solana Seeker & Android System Hardware Suite**:
  - **`BiometricPrompt` + StrongBox Enclave:** Hardware authentication before signing swaps above your USD threshold and before editing risk caps.
  - **Continuous Audio Pipeline & Glass Haptics:** On-device `SpeechRecognizer` with audio-focus ducking, `"Hello"` / `"Ticko"` wake-word loop, Gemini TTS replies, Apple-style glass audio chimes (`GlassAudioCueEngine`), and tactile haptics (`HapticFeedbackEngine`).
  - **Motion & Environment Sensors (`SeekerSensorMonitor`):** Shake-to-Cancel during the 3-second trade countdown, Flip-to-Mute privacy shield, and Sunlight high-contrast auto-boost.
  - **CameraX + ML Kit Barcode/QR Scanner & NFC HCE:** Scan SPL mint QRs or tap two phones via Android NFC HCE (`SeekerNfcHceService`) to share trade intents.
  - **Quick Settings Tile, PiP & Glance Home Widget:** Launch voice capture from the Android shade (`VoiceTraderTileService`), float a live mini-chart in Picture-in-Picture, or tap `"Speak"` directly from the home-screen widget.

---

## 4. Complete Screen & Surface Map (Every Screen Available in Ticko)

Ticko delivers **8 dedicated Compose screens** plus **6 native execution & hardware surfaces**:

### Core Application Screens
1. **Portfolio-First Home Hub & Tradeable Carousel (`HomeHubScreen`)**
   - *First Launch Surface:* Editorial *"What are we trading today?"* workspace led by the **Mainnet Portfolio Hero Card** (`$0.00 USDC` on launch -> live `SOL × CoinGecko Price = USDC` after MWA connect), with 3D-badged **Connect Wallet**, **Deposit** (Mainnet QR + 1-tap copy), and **Withdraw** (MWA `SystemProgram::Transfer` sheet) controls, **"Hello / Ticko Armed"** Voice Stage pills, horizontal **Analyze & Trade on Solana** live carousel, **AI Analysis Shortcuts**, and pinned glass prompt composer + Voice Orb trigger.
2. **Optional MWA Wallet Connect Bento Gate (`WalletConnectGateScreen`)**
   - *Wallet Discovery Surface:* Structured 2×2 Apple-glass Bento Grid featuring 3D SVG icons (`ic_3d_wallet_vault`, `ic_3d_biometric_lock`, `ic_3d_mic_orb`, `ic_3d_coingecko_pulse`), a 2×2 Compatible Solana Wallets grid (`Seeker Seed Vault`, `Phantom`, `Solflare`, `Fake Wallet`), CoinGecko attribution badge, and a **Skip (Dev)** preview bypass button.
3. **3D Voice Orb Stage (`VoiceOrbStageScreen`)**
   - Full-screen audio-reactive **Iridescent 3D Equalizer Orb**, live **Wake: "Hello" / "Ticko" ON/OFF** pill, real-time partial transcript display, mute/keyboard toggle, inline text fallback (for mic-less emulators), radiant ember mic button, and instant jump to Chat Box.
4. **Framed Conversational AI & MCP Chat (`ChatBoxScreen`)**
   - Threaded Gemini + CoinGecko MCP assistant with clickable suggested token swap pills, inline token detail inspection, verified post-connect AI check-in banner, and 1-tap **Review Staged Swap** resume pill.
5. **Solana Markets, Whale Radar & MCP Explorer (`MarketsAndMcpScreen`)**
   - Live filterable Solana pool search, Core Solana Assets horizontal strip, **DePIN / AI Agents / Solana Meme** sector intelligence cards, interactive **Gemini + CoinGecko MCP** prompt box, and **Live Pools | Whale Radar** toggle scoring 1h volume-to-liquidity turnover and tx velocity.
6. **Token Detail & Interactive Charting (`TokenDetailScreen`)**
   - Full **60m CoinGecko OHLCV Area Chart** supporting touch tap & horizontal drag scrubbing, detailed **Liquidity & Rug-Pull Shield** risk breakdown card, verified mint copy control, pool liquidity/24h volume/1h tx telemetry, order-size selector (`$10` / `$25` / `$50` / `$100`), **Stage Swap via Jupiter**, **Arm Watcher (-5% Dip Auto-Buy)**, and **Price Alert Only (+5% Target)**.
7. **Activity & Automation Drawer (`ActivityDrawerScreen`)**
   - 4-tab glass workspace:
     - **Alerts:** Live conditional price watchers & alert-only triggers with progress bars and toggles.
     - **Strategies:** **Smart Voice DCA & Auto-Take-Profit** rules (`Weekly $25 SOL`, `Daily $10 JUP`, `TP +25% SOL` presets + voice-created schedules).
     - **Portfolio:** **Portfolio Health Rebalancer** scanning Mainnet SOL + SPL tokens into a live Canvas allocation donut, health score, and 1-tap rebalance buttons.
     - **Receipts:** Persistent trade ledger linking directly to **Solscan** and **SolanaFM**.
8. **Wallet, StrongBox Guardrails & Seeker Settings (`WalletSettingsScreen`)**
   - Connected MWA wallet session card + Seeker Genesis badge, StrongBox sliders (`Max Trade USD`, `Max Slippage bps`, `Min Pool Liquidity Floor`, and `BiometricPrompt USD Threshold`), Light Pearl Glass Mode switch, Apple Glass Audio Cues switch + test chime button, **Hands-Free Wake Word ("Hello" / "Ticko")** toggle, and live sensor/NFC telemetry readouts.

### Execution, Overlay & Hardware Surfaces
9. **Jupiter Swap Execution Sheet (`ExecutionBottomSheet`)** — Slide-to-confirm & Authorize button, 3-second Shake-to-Cancel countdown, Rug-Pull Shield badge, configurable Biometric Policy badge, 60m sparkline, NFC Share button, and Solscan confirmation card.
10. **CameraX QR & NFC Scanner Overlay (`ScannerOverlay`)** — Live camera barcode/Solana Pay mint detection + NFC receiver banner + 1-tap Quick Buy.
11. **Floating In-App Alert Banner (`FloatingInAppAlertBanner`)** — Top liquid-glass banner triggered by 15s live polling when a price target, DCA, or Take-Profit fires, offering instant **Stage** or **Inspect** actions.
12. **Picture-in-Picture Live Mini Ticker (`PipMiniTickerSurface`)** — Compact 16:9 floating window showing active token price & sparkline when multitasking.
13. **Jetpack Glance Home Screen Widget (`VoiceTraderGlanceWidget`)** — Live SOL quote, top 3 trending Solana pools, `"Data by CoinGecko"` footer, and 1-tap **Speak** deep link.
14. **Android Quick Settings Tile (`VoiceTraderTileService`) & Push Notifications (`WatcherNotificationHelper`)** — Shade toggle launching `voicetrader://trade?autoListen=true` and high-priority notifications with **One-Tap Swap ($X)** deep links that auto-stage upon wallet verification.

---

## 5. 3-Minute Demo Storyboard & Screen Flow

| Stage | Window | Key Ticko Surfaces Exercised | Core Proof Point for Judges |
| :--- | :--- | :--- | :--- |
| **1. Portfolio Launch & Connect** | `0:00 – 0:30` | [`HomeHubScreen`](app/src/main/java/com/example/ui/screens/HomeHubScreen.kt), [`PortfolioComponents`](app/src/main/java/com/example/ui/components/PortfolioComponents.kt) | Launches straight into Portfolio Home at `$0.00 USDC` -> connect via MWA (`Seed Vault`, `Phantom`, `Solflare`, `Fake Wallet`) -> live Mainnet SOL valued in USDC + QR Deposit & MWA Withdraw sheets. |
| **2. Wake-Word & CoinGecko Data** | `0:30 – 1:15` | [`HomeHubScreen`](app/src/main/java/com/example/ui/screens/HomeHubScreen.kt), [`VoiceOrbStageScreen`](app/src/main/java/com/example/ui/screens/VoiceOrbStageScreen.kt), [`MarketsAndMcpScreen`](app/src/main/java/com/example/ui/screens/MarketsAndMcpScreen.kt), [`TokenDetailScreen`](app/src/main/java/com/example/ui/screens/TokenDetailScreen.kt) | Say *"Hello"* or *"Ticko"* hands-free -> live CoinGecko 1h trending carousel, Whale Momentum Radar, scrubbable 60m OHLCV chart, and Rug-Pull Shield risk grade. |
| **3. AI Check-In & Biometric MWA Swap** | `1:15 – 2:20` | [`ChatBoxScreen`](app/src/main/java/com/example/ui/screens/ChatBoxScreen.kt), [`ExecutionBottomSheet`](app/src/main/java/com/example/ui/screens/ExecutionBottomSheet.kt) | CoinGecko Remote MCP + Gemini AI check-in -> Jupiter quote staging -> `BiometricPrompt` gate -> MWA 2.2 wallet signature -> live Solscan tx confirmation. |
| **4. Automation & Rebalancing** | `2:20 – 3:00` | [`ActivityDrawerScreen`](app/src/main/java/com/example/ui/screens/ActivityDrawerScreen.kt), [`WalletSettingsScreen`](app/src/main/java/com/example/ui/screens/WalletSettingsScreen.kt) | Voice DCA (`Weekly $25 SOL`), Take-Profit / Dip Alerts with One-Tap Swap notifications, and On-Chain Mainnet Portfolio Health Rebalancer. |

### Recommended ≤ 3-Minute Demo Flow
1. **0:00 – 0:30 | Portfolio Home & MWA Connect:** Open **Ticko** directly on **Portfolio Home** showing `$0.00 USDC` -> tap **Connect Wallet** (`Seed Vault` / `Phantom` / `Fake Wallet`) -> watch Mainnet SOL balance populate live in **USDC**, then showcase **Deposit** (Mainnet QR) & **Withdraw** (MWA transfer).
2. **0:30 – 1:15 | Hands-Free `"Hello"` / `"Ticko"` & CoinGecko Intelligence:** Say *"Ticko, buy $25 of SOL"* or *"What's trending on Solana?"* -> show the Home **Tradeable Analysis Carousel**, **Markets -> Whale Radar**, and touch-scrubbable 60m CoinGecko OHLCV + **Rug-Pull Shield** in **Token Detail**.
3. **1:15 – 2:20 | Conversational AI Check-In, Biometrics & MWA Sign:** Stage a swap -> review the Rug-Pull Shield & Biometric Policy badge -> authenticate via `BiometricPrompt` -> sign inside MWA wallet -> hear the Apple-glass chime & inspect the live Solscan transaction link.
4. **2:20 – 3:00 | Alerts, Smart DCA & Portfolio Rebalancer:** Arm a voice alert (*"Alert me if SOL hits 200"*) & Weekly DCA, trigger a notification/banner **One-Tap Swap**, and show **Portfolio Health Rebalancer**.

---

## 6. Judge Setup, `.env.example` & Automated Testing

### 1. Prerequisites
- **Android Studio** (Meerkat+) with **JDK 17+** and **Android SDK 36** (`minSdk = 24`, `targetSdk = 36`).
- A **Solana Seeker**, Android phone with Phantom/Solflare/Seed Vault, or an Android Emulator with [**Solana Mobile Fake Wallet**](https://github.com/solana-mobile/mobile-wallet-adapter/tree/main/android/fakewallet).

### 2. Clone & Configure `.env` (Zero API Keys Committed)
```bash
git clone https://github.com/e-myrax/Ticko.git
cd Ticko
cp .env.example .env
```

`.env.example` intentionally contains **zero API keys**:
```properties
# Optional CoinGecko proxy base URL (do NOT bundle CoinGecko API keys inside the APK).
# Leave as public CoinGecko API or point to your own backend proxy that injects auth headers server-side.
COINGECKO_PROXY_URL=https://api.coingecko.com
```
> **Cloud Gemini AI Synthesis:** Uses **Firebase AI Logic (`Firebase.ai`) + App Check** (no client `GEMINI_API_KEY`). Supply your own `google-services.json` in `app/` if binding to a custom Firebase project; all deterministic voice commands, CoinGecko analytics, and Jupiter staging also operate out of the box.

### 3. Verify Tests, Build APK / AAB & Install
```bash
# Run all 23 unit & Robolectric Compose UI tests
./gradlew :app:testDebugUnitTest

# Build local Debug APK & Android App Bundle (generated under app/build/outputs/)
./gradlew :app:assembleDebug :app:bundleDebug

# Or install directly via ADB onto a connected Android / Seeker device:
./gradlew :app:installDebug
```

> **One-Time GitHub Actions Check:** After pushing to `e-myrax/Ticko`, open **Settings -> Actions -> General -> Workflow permissions** on GitHub and ensure **Read and write permissions** is enabled so [`.github/workflows/release-apk.yml`](.github/workflows/release-apk.yml) can attach `Ticko-debug.apk` & `Ticko-debug.aab` directly to **Releases**.

---

## 7. Superteam Earn Submission Copy (Ready to Paste)

> **Project Name & One-Line Pitch**  
> **Ticko** — Hands-free voice & AI trading co-pilot for Solana Seeker: say *"Hello"* or *"Ticko"* after connecting via MWA to screen tokens with CoinGecko Rug-Pull Shields, spot Whale Momentum flow, set Voice DCA/Alerts, and sign Jupiter swaps biometrically.

> **What Role Does CoinGecko API Play in Your Project?**  
> CoinGecko powers every intelligence, safety, and execution layer in Ticko without exposing any API keys in the APK: `simple/price` and `onchain/simple/networks/solana/token_price` drive real-time pricing and 15s alert/DCA watchers; `onchain/networks/solana/trending_pools` and `ohlcv/minute` power the Home tradeable carousel, Whale Momentum Radar, and interactive charts; `onchain/networks/solana/tokens/{address}` verifies SPL mints and pool reserves for our Pre-Trade Rug-Pull Shield; `coins/categories` & `coins/markets` drive sector intelligence; and CoinGecko Remote MCP (`mcp.api.coingecko.com/mcp`) powers conversational Gemini trade check-ins.

---

## 8. What Was Built From 1 Dec Onwards

- **Dec 1 – Dec 3:** Initialized native Kotlin + Jetpack Compose architecture (`com.aistudio.voicetrader.kxmvqr`), CoinGecko REST + On-Chain DEX networking, Jupiter v6/Lite swap quote & transaction builder, Solana Mainnet JSON-RPC queries, and MWA 2.2 Seed Vault session & signing.
- **Dec 4 – Dec 5:** Added CoinGecko Remote MCP (`CoinGeckoMcpClient`), Firebase AI Logic + App Check synthesis, on-device `SpeechRecognizer`, `SeekerSensorMonitor` (Shake-to-Cancel, Flip-to-Mute, Sunlight boost), CameraX ML Kit QR scanner, NFC HCE trade sharing, Quick Settings Tile, Picture-in-Picture ticker, WorkManager background watchers, and Jetpack Glance Widget.
- **Dec 6 – Dec 7:** Built Obsidian + Iridescent Liquid Glass UI (`LiquidGlassCard`, `LiquidGlassPill`, floating dock), custom 3D SVG icons (`ic_3d_*`), Home Tradeable Analysis Carousel, and post-connect AI check-in flow.
- **Dec 8:** Shipped Apple-style glass audio cues + haptics, real-time 15s push notifications + Floating In-App Alert Banner, configurable `BiometricPrompt` USD swap threshold, and four signature features (**Pre-Trade Rug-Pull Shield**, **Whale Momentum Radar**, **Smart Voice DCA & Take-Profit**, **Portfolio Health Rebalancer**).
- **Dec 9:** Removed all CoinGecko API keys from `.env.example`/`BuildConfig`/APK (routing cleanly via public endpoints + `COINGECKO_PROXY_URL`), implemented **Continuous `"Hello"` / `"Ticko"` Wake-Word Listening**, added the **Structured Liquid-Glass MWA Wallet Connect Gate** (with `Skip (Dev)` preview mode), enforced universal **CoinGecko API attribution** across every screen + widget, added **One-Tap Swap** alert deep links, configured [`.github/workflows/release-apk.yml`](.github/workflows/release-apk.yml) to auto-publish `Ticko-debug.apk` & `Ticko-debug.aab` to GitHub Releases on `e-myrax/Ticko`, and verified all unit/Robolectric Compose UI tests + APK/AAB builds.

---

<div align="center">
Built natively for the Solana Mobile × CoinGecko Hackathon. Market intelligence powered by <a href="https://www.coingecko.com/en/api">CoinGecko API</a>.
</div>
