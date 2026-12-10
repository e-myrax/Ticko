<div align="center">

<!-- Replace with a custom banner or app icon if desired -->
# CoinGecko VoiceTrader — Solana Seeker Edition

**Eyes-free voice & conversational AI trading terminal for Solana Mobile — powered by live CoinGecko REST + On-Chain DEX APIs, CoinGecko Remote MCP, Gemini AI, Jupiter Aggregator, and Solana Mobile Wallet Adapter (MWA).**

[![Platform](https://img.shields.io/badge/Platform-Android%20%7C%20Solana%20Seeker-14F195?style=for-the-badge&logo=android&logoColor=black)](https://solanamobile.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4%20%7C%20Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![CoinGecko](https://img.shields.io/badge/Data-CoinGecko%20API%20%2B%20MCP-65B72A?style=for-the-badge&logo=coingecko&logoColor=white)](https://www.coingecko.com/en/api)
[![Solana MWA](https://img.shields.io/badge/Solana-MWA%202.2%20%2B%20Seed%20Vault-9945FF?style=for-the-badge&logo=solana&logoColor=white)](https://docs.solanamobile.com/)

### Quick Submission Links

| Resource | Link |
| :--- | :--- |
| **Public GitHub Repository** | [`https://github.com/emyrax/VoiceTrader`](https://github.com/emyrax/VoiceTrader) *(replace repo slug if pushing to [`emyrax/Pocket-Dex-`](https://github.com/emyrax/Pocket-Dex-))* |
| **Installable Android APK** | [**Download Latest Release APK (`app-debug.apk`)**](https://github.com/emyrax/VoiceTrader/releases/latest/download/app-debug.apk) *(local build: `app/build/outputs/apk/debug/app-debug.apk`)* |
| **Android App Bundle (AAB)** | `app/build/outputs/bundle/debug/app-debug.aab` |
| **3-Minute Demo Video** | [**Watch Demo Video (YouTube / Loom / X)**](https://your-demo-video-link-here) *(update before submitting)* |
| **Live App Preview** | [**AI Studio App Preview**](https://ais-pre-mjpcqgdczxsgd5u3jos7td-222627781775.europe-west1.run.app) |

</div>

---

## Superteam Earn Submission Copy (Ready to Paste)

> **Project Name & One-Line Pitch**  
> **CoinGecko VoiceTrader** — Your hands-free AI & voice trading co-pilot for Solana Seeker, pairing real-time CoinGecko on-chain DEX intelligence and Rug-Pull Shields with conversational Gemini trade check-ins, Jupiter swaps, and biometric Mobile Wallet Adapter execution.

> **What Role Does CoinGecko API Play in Your Project?**  
> CoinGecko powers every market surface in VoiceTrader: `simple/price` and `onchain/simple/networks/solana/token_price` drive real-time quotes; `onchain/networks/solana/trending_pools` and `ohlcv/minute` fuel the live tradeable carousel, Whale Momentum Radar, and interactive scrubbable charts; `onchain/networks/solana/tokens/{address}` verifies real SPL mint addresses and pool liquidity for our Pre-Trade Rug-Pull Shield; `coins/categories` & `coins/markets` power DePIN/AI/Meme sector queries; and the remote **CoinGecko MCP Server** integrates directly with Gemini AI for natural-language market synthesis.

---

## Why Judges Love VoiceTrader (Rubric Alignment)

| Judging Criterion | How VoiceTrader Delivers |
| :--- | :--- |
| **Usefulness** | Solves mobile trading friction on the go: speak or type natural commands (*"Buy $25 of BONK"*, *"Alert me if SOL hits $200"*, *"Set weekly $25 DCA into SOL"*) with hands-free audio cues, Rug-Pull liquidity protection, and background price/strategy alerts. |
| **CoinGecko Data at Work** | Every price, chart, token verification check, whale velocity score, sector summary, and swap guardrail is driven live by CoinGecko v3 REST, On-Chain DEX Pool endpoints, 60m OHLCV candles, and CoinGecko MCP—never static or mocked data. |
| **Execution (End-to-End)** | Installable APK connects to Solana Seeker Seed Vault, Phantom, Solflare, or the Solana Mobile **Fake Wallet**, runs a conversational AI check-in, stages a real Jupiter swap transaction, enforces configurable `BiometricPrompt` gating, and signs & broadcasts via MWA. |
| **Solana Integration** | Uses Mobile Wallet Adapter (`2.2.0-agp9-beta1`), Jupiter v6/Lite swap routing, Solana Mainnet JSON-RPC (`getBalance`, Token-2022 Seeker Genesis Token check, SPL token portfolio balances, `getSignatureStatuses`), NFC HCE trade sharing, and StrongBox-encrypted guardrails. |
| **Design & Demo** | Apple-style liquid glassmorphism with iridescent blue-violet & ember-orange depth, custom 3D SVG iconography, spring screen transitions, scrubbable OHLCV charts, and a clear sub-3-minute connect-chat-sign walkthrough. |

---

## Standout Features

1. **Voice Orb Stage & Conversational AI Trade Check-In**  
   Hands-free on-device speech recognition with audio ducking, an audio-reactive 3D iridescent orb, and a typed inline fallback. Before signing high-conviction trades, VoiceTrader guides users through a conversational Wallet-to-AI check-in via **Gemini AI + CoinGecko MCP** to verify thesis, liquidity, and price impact.
2. **Pre-Trade Rug-Pull & Liquidity Risk Shield** (`SolanaTradingIntelligence.assessTokenSafety`)  
   Evaluates every token against live CoinGecko pool liquidity reserves (`reserve_in_usd`), 1h transaction counts, extreme 24h volatility spikes, verified CoinGecko ID presence, and Jupiter price impact—tagging tokens as **SAFE**, **CAUTION**, or **HIGH RISK** directly on the carousel, Token Detail, Markets, and Swap Sheet.
3. **Whale & Trending Pool Momentum Radar** (`MarketsAndMcpScreen`)  
   Dedicated **Live Pools | Whale Radar** mode scoring trending Solana pools by 1h volume-to-liquidity turnover, transaction velocity, and momentum surges—helping traders spot real on-chain flow instead of stale lists.
4. **Smart Voice DCA & Auto-Take-Profit Strategies** (`StrategyOrderEntity` + `PriceWatcherWorker`)  
   Arm recurring Dollar-Cost Averaging or Take-Profit targets by voice or tap (*"Set weekly $25 DCA into SOL"*), tracked persistently in Room and monitored in the background via WorkManager.
5. **Voice-Guided Portfolio Health Rebalancer** (`SolanaRpcClient.getSplTokenBalances`)  
   Reads real SOL and SPL token balances from Solana Mainnet RPC, values them with live CoinGecko prices, renders a custom Canvas donut allocation chart, and surfaces one-tap rebalance suggestions.
6. **Configurable `BiometricPrompt` Swap Guardrails & Glass Audio/Haptics**  
   Set your USD threshold (e.g., `$100` or `Always`) in Wallet Settings: trades above the limit require Android `BiometricPrompt` authentication before MWA signing, accompanied by subtle Apple-style glass chime cues (`GlassAudioCueEngine`) and haptic primitives (`HapticFeedbackEngine`).
7. **Real-Time Push Notifications & Floating In-App Alert Banner**  
   15-second foreground price/strategy polling plus WorkManager background checks trigger Android notifications (`WatcherNotificationHelper`) and a floating glass banner (`FloatingInAppAlertBanner`) with one-tap swap staging.

---

## Screenshots & Visual Showcase

> **Template Note:** Before finalizing your GitHub submission, save **2 to 4** fresh screenshots or GIFs from your Seeker device or Android Emulator into `docs/screenshots/` using the filenames below (or update the paths). An existing emulator build preview is also stored at `public/assets/aistudio/Screenshot_2026-12-08-14-15-59-142_com.android.chrome_2a1c7007.jpg`.

<div align="center">
<table>
  <tr>
    <td align="center"><strong>1. Home Hub & Tradeable Carousel</strong></td>
    <td align="center"><strong>2. Voice Orb Stage</strong></td>
    <td align="center"><strong>3. Whale Radar & Token Detail</strong></td>
    <td align="center"><strong>4. Biometric MWA Swap Sheet</strong></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/01-home-hub.png" alt="Home Hub and Tradeable Carousel" width="210"/></td>
    <td><img src="docs/screenshots/02-voice-orb.png" alt="Audio-Reactive Voice Orb Stage" width="210"/></td>
    <td><img src="docs/screenshots/03-markets-radar.png" alt="Whale Momentum Radar and OHLCV Detail" width="210"/></td>
    <td><img src="docs/screenshots/04-mwa-swap-sheet.png" alt="MWA Swap Execution and Biometric Shield" width="210"/></td>
  </tr>
</table>
</div>

---

## How CoinGecko API is Used

All market discovery, token verification, charting, and conversational intelligence run through `CoinGeckoApiService.kt`, `MarketRepository.kt`, and `CoinGeckoMcpClient.kt` (supporting Public, Demo via `x-cg-demo-api-key`, and Pro/Analyst via `x-cg-pro-api-key`):

| CoinGecko Endpoint / Service | Purpose in VoiceTrader |
| :--- | :--- |
| `GET /api/v3/simple/price` | Live USD price, 24h % change, and 24h volume for SOL, USDC, BONK, JUP, JTO, WIF, PYTH, RENDER, HNT, RAY, and POPCAT. |
| `GET /api/v3/onchain/simple/networks/solana/token_price/{addresses}` | Fallback & multi-mint real-time on-chain token pricing by SPL mint address. |
| `GET /api/v3/onchain/networks/solana/trending_pools?include=base_token,quote_token,dex&duration=1h` | Powers the Home tradeable analysis carousel, Whale Momentum Radar velocity scoring, and the Jetpack Glance home widget. |
| `GET /api/v3/onchain/networks/solana/tokens/{token_address}` & `.../pools` | Anti-spoofing token verification, SPL decimal resolution, DEX pool discovery, and Liquidity Reserve checks for the Rug-Pull Shield. |
| `GET /api/v3/onchain/search/pools?network=solana` | Natural-language and ticker-to-mint resolution for long-tail Solana DEX pairs. |
| `GET /api/v3/onchain/networks/solana/pools/{pool_address}/ohlcv/minute?limit=60` | 60-minute OHLCV candlesticks rendered as carousel sparklines and touch-scrubbable price charts in `TokenDetailScreen`. |
| `GET /api/v3/coins/categories` & `GET /api/v3/coins/markets` | Sector intelligence pills (**DePIN**, **AI Agents**, **Solana Meme**) and voice sector briefings. |
| **CoinGecko Remote MCP** (`https://mcp.api.coingecko.com/mcp` / `mcp.pro-api.coingecko.com/mcp`) | Streamable HTTP JSON-RPC 2.0 client (`initialize`, `tools/list`, `tools/call` for `search_docs` & `get_simple_price`) integrated with Gemini AI in Chat Box & Markets MCP Explorer. |

### CoinGecko Attribution

CoinGecko API data is explicitly attributed across all UI surfaces where market data is displayed—including the **CoinGecko VoiceTrader** header, **Live CoinGecko v3** Markets subtitle, **ON-CHAIN TELEMETRY / CoinGecko 60m OHLCV** panels, **Verified on CoinGecko** execution badge, **CoinGecko Watcher Monitor / Trigger** notifications, and the **CoinGecko Live** Glance widget—as well as in this repository's documentation.

---

## How Solana Mobile is Used

VoiceTrader is engineered specifically for **Solana Seeker** and MWA-compatible Android devices:

- **Mobile Wallet Adapter 2.2 (`SolanaWalletManager.kt`)**:
  - Uses `com.solanamobile:mobile-wallet-adapter-clientlib-ktx:2.2.0-agp9-beta1` bound to `Solana.Mainnet`.
  - `connectWallet()` executes `walletAdapter.transact(sender)` to authorize Seed Vault, Phantom, Solflare, Backpack, or the Solana Mobile **Fake Wallet**, encoding Base58 public keys and persisting encrypted auth tokens inside `SecurityEnclaveManager`.
  - `signAndSendSerializedTransaction()` passes serialized Jupiter `VersionedTransaction` bytes directly to `signAndSendTransactions(...)` inside an active MWA session and verifies finality via `getSignatureStatuses`.
  - `signMessage()` supports detached message attestation via `signMessagesDetached(...)` for off-chain / NFC trade intent verification.
- **Seeker Genesis Token & On-Chain RPC (`SolanaRpcClient.kt`)**:
  - Queries Solana Mainnet `getBalance` for live SOL balances, Token-2022 `getTokenAccountsByOwner` to verify **Seeker Genesis Token** ownership (unlocking the Seeker Genesis Crown badge), and standard SPL token accounts (`TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA`) to calculate real portfolio health & rebalance allocations.
- **Jupiter Aggregator v6 / Lite Routing (`JupiterApiService.kt`)**:
  - Fetches optimal Solana swap quotes (`GET /quote`) with slippage enforcement and constructs ready-to-sign transactions (`POST /swap`) with automatic fallback to `lite-api.jup.ag/swap/v1/`.
- **Seeker Hardware & Android System Surfaces**:
  - **Biometric & StrongBox Enclave**: `BiometricPrompt` authentication for swaps above the user's configured USD threshold + `EncryptedSharedPreferences` / StrongBox-backed guardrail storage.
  - **Voice & Audio**: On-device `SpeechRecognizer` with audio focus ducking + `GlassAudioCueEngine` + `HapticFeedbackEngine`.
  - **Motion Sensors (`SeekerSensorMonitor`)**: Accelerometer Shake-to-Cancel staged swaps, proximity/orientation Flip-to-Mute voice output, and ambient light sensor high-contrast boost.
  - **CameraX + ML Kit QR Scanner**: Instant camera scanning of Solana SPL mint addresses or Solana Pay URIs.
  - **NFC HCE (`SeekerNfcHceService`) & NDEF**: Tap-to-share or receive Solana trade intents between Seeker devices.
  - **Quick Settings Tile, PiP & Glance Home Widget**: Instant voice launch from Android Quick Settings (`VoiceTraderTileService`), Picture-in-Picture ticker mode, and live SOL + trending pools Glance widget (`VoiceTraderGlanceWidget`).

---

## Setup Steps & Environment Configuration

### 1. Prerequisites
- **Android Studio** (Meerkat / Narwhal or newer) with **JDK 17+** and **Android SDK 36** (`minSdk = 24`, `targetSdk = 36`).
- A **Solana Seeker** device, physical Android phone with Phantom/Solflare/Seed Vault, or an Android Emulator running the [**Solana Mobile Fake Wallet**](https://github.com/solana-mobile/mobile-wallet-adapter/tree/main/android/fakewallet).

### 2. Clone & Configure `.env` (No Real Keys Committed)
```bash
git clone https://github.com/emyrax/VoiceTrader.git
cd VoiceTrader
cp .env.example .env
```

Inspect `.env.example` (already included at the repository root — **never commit real API keys**):
```properties
# Optional CoinGecko Pro API Key (leave as placeholder to use public CoinGecko REST + MCP endpoints).
# Users can configure this securely in the AI Studio Secrets panel.
COINGECKO_PRO_API_KEY=PLACEHOLDER_OPTIONAL
# Optional CoinGecko Demo API Key
COINGECKO_DEMO_API_KEY=PLACEHOLDER_OPTIONAL
```
> **Out-of-the-Box Public Mode:** Leaving placeholders as-is automatically routes all requests to CoinGecko's public REST v3 and public MCP endpoints (`api.coingecko.com/api/v3/` and `mcp.api.coingecko.com/mcp`) with zero configuration required. Adding a CoinGecko Demo or Analyst/Pro key in `.env` automatically upgrades request headers (`x-cg-demo-api-key` / `x-cg-pro-api-key`) and switches to `pro-api.coingecko.com` / `mcp.pro-api.coingecko.com`.
>
> **Cloud Gemini AI Synthesis:** Conversational AI uses **Firebase AI Logic (`Firebase.ai`) + App Check** (no raw `GEMINI_API_KEY` needed in client code). To enable cloud Gemini in your own Firebase project, place your `google-services.json` in `app/`. All fast-path voice commands, CoinGecko analytics, and Jupiter staging also run seamlessly without it.

### 3. Build, Test & Package APK / AAB
```bash
# Run all 19 unit and Robolectric Compose UI tests
./gradlew :app:testDebugUnitTest

# Build installable Debug APK -> app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleDebug

# Build Android App Bundle -> app/build/outputs/bundle/debug/app-debug.aab
./gradlew :app:bundleDebug
```

### 4. End-to-End Judge Walkthrough (Device or Emulator + Fake Wallet)
1. Install `app-debug.apk` on your Seeker, Android device, or emulator (with Solana Mobile Fake Wallet or Phantom installed).
2. Open **VoiceTrader** and tap **Connect Wallet & Start AI Chat** on the Home screen (or open **Wallet** in the bottom dock) to trigger the **MWA `transact`** authorization flow.
3. Ask the AI a quick market question in Chat or Voice Orb (e.g., *"What's trending on Solana today?"* or *"Analyze BONK liquidity"*), powered live by CoinGecko + MCP.
4. Tap **Swap $10** on the **Tradeable Analysis Carousel** or speak *"Buy $25 of SOL"* — review the **Rug-Pull Shield**, **Jupiter Route**, and **Biometric Policy** chip on the Execution Sheet.
5. Tap **Confirm & Sign** -> authenticate with `BiometricPrompt` (when above your USD threshold) -> approve inside your MWA wallet / Fake Wallet -> inspect the confirmed Solscan transaction signature.

---

## Project Architecture

```text
app/src/main/java/com/example/
├── MainActivity.kt                      # Single-activity Compose shell, MWA ActivityResultSender, PiP, BiometricPrompt, spring AnimatedContent
├── VoiceTraderApplication.kt            # Dependency graph initialization (Repositories, WalletManager, Room, AI)
├── data/
│   ├── local/                           # Room v2 DB (PriceWatcherEntity, StrategyOrderEntity, TradeReceiptEntity)
│   ├── remote/                          # CoinGeckoApiService, CoinGeckoMcpClient, JupiterApiService, SolanaRpcClient
│   ├── repository/                      # MarketRepository (CoinGecko + Jupiter) & WatcherAndTradeRepository
│   └── security/                        # SecurityEnclaveManager (StrongBox/EncryptedPrefs + Biometric thresholds)
├── domain/
│   ├── ai/                              # GeminiAiRepository (Firebase AI Logic + CoinGecko MCP synthesis)
│   ├── intelligence/                    # SolanaTradingIntelligence (Rug-Pull Shield, Whale Radar, Portfolio Rebalancer)
│   ├── model/                           # Immutable UI, quote, alert, radar, and guardrail domain models
│   └── nlp/                             # Fast-path deterministic voice/text intent parser
├── hardware/                            # AudioVoicePipeline, GlassAudioCueEngine, HapticFeedbackEngine, SeekerSensorMonitor, NfcTradeManager
├── service/                             # WatcherNotificationHelper, VoiceTraderTileService, SeekerNfcHceService, Foreground services
├── solana/                              # SolanaWalletManager (MWA 2.2 connect, signAndSendTransactions, signMessagesDetached)
├── widget/                              # VoiceTraderGlanceWidget (Jetpack Glance home screen ticker + quick voice launch)
└── worker/                              # PriceWatcherWorker (WorkManager background price alerts, auto-buys, DCA & take-profit)
```

---

## What Was Built from 1 Dec Onwards

This repository was engineered from scratch during **December 1 – December 8, 2026** for the Solana Mobile × CoinGecko hackathon track:

- **Dec 1 – Dec 3 (Core Architecture, CoinGecko & MWA Foundation):**  
  Set up native Kotlin + Jetpack Compose project (`com.aistudio.voicetrader.kxmvqr`), Retrofit/Gson networking for CoinGecko v3 & On-Chain Solana DEX endpoints, Jupiter v6/Lite quote & swap transaction builder, `SolanaRpcClient` Mainnet queries, and `SolanaWalletManager` MWA session & transaction signing.
- **Dec 4 – Dec 5 (Intelligence Engine, CoinGecko MCP & Seeker Hardware Suite):**  
  Integrated Streamable HTTP JSON-RPC 2.0 `CoinGeckoMcpClient`, Firebase AI Logic + App Check conversational synthesis, on-device `SpeechRecognizer` with audio ducking, `SeekerSensorMonitor` (Shake-to-Cancel / Flip-to-Mute / Lux boost), CameraX ML Kit QR scanner, NFC HCE trade sharing, Quick Settings Tile, Picture-in-Picture ticker, WorkManager background watchers, and the Jetpack Glance home widget.
- **Dec 6 – Dec 7 (Apple-Style Liquid Glassmorphism, 3D SVG Icons & Conversational Trade Flow):**  
  Redesigned all screens with deep obsidian/iridescent glass surfaces (`LiquidGlassCard`, `LiquidGlassPill`, floating bottom dock), custom 3D SVG vector badges (`ic_3d_*`), a live **Tradeable Analysis Carousel** with OHLCV sparklines, and the mandatory Wallet-Connect -> Conversational AI Check-In flow prior to swap signing.
- **Dec 8 (Signature Intelligence Features, Biometric Thresholds, Audio/Haptics & Verification):**  
  Added **Apple-style glass audio chimes** (`GlassAudioCueEngine`) & subtle haptics, real-time 15s foreground + WorkManager **push notifications & Floating In-App Alert Banner**, configurable **`BiometricPrompt` USD swap threshold**, and four live-data signature features (**Pre-Trade Rug-Pull & Liquidity Risk Shield**, **Whale & Trending Pool Momentum Radar**, **Smart Voice DCA & Auto-Take-Profit**, and **Voice-Guided Portfolio Health Rebalancer**), verified with 19 passing unit/Robolectric Compose UI tests and debug APK/AAB builds.

---

## Demo Video Storyboard (For Recording Your ≤ 3 Min Walkthrough)

1. **0:00 – 0:25 | Hook & Home Hub:** Show the Apple-style glassmorphism Home Hub, 3D icons, and live CoinGecko tradeable carousel.
2. **0:25 – 1:05 | MWA Wallet Connect & Seeker Genesis Check:** Tap **Connect Wallet & Start AI Chat**, authorize with Fake Wallet / Seed Vault / Phantom, and show live SOL balance + wallet badge.
3. **1:05 – 1:50 | Voice Orb + CoinGecko MCP + Whale Radar:** Trigger the Voice Orb (or inline input), ask *"What's trending on Solana?"*, browse **Markets → Whale Radar**, and scrub the 60m CoinGecko OHLCV chart + **Rug-Pull Shield** on **Token Detail**.
4. **1:50 – 2:45 | Conversational Check-In -> BiometricPrompt -> MWA Sign & Send:** Stage a swap, trigger `BiometricPrompt`, sign in MWA wallet, show the glass audio chime/haptic confirmation + Solscan transaction signature, and close on Portfolio Health / Strategies.

---

## License

Built for the Solana Mobile × CoinGecko Hackathon. Market data powered by [CoinGecko](https://www.coingecko.com/en/api).
