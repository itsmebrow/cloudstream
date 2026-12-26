# CineFlix development

This independent CloudStream-based Android project uses application ID `com.simple.cineflix.cs`. Keep the upstream Kotlin namespace for source and extension compatibility. Preserve the GPL-3.0 license and upstream attribution. Publish corresponding source with distributed builds.

## Integration boundaries

- The legacy CineFlix apps, keys, Firebase, and deployment repositories are not changed.
- APK updates use this fork's release repository, not upstream releases. Configure an independent signing and release workflow before distribution.
- Preserve the existing extension manager, playback, search, download, and TV implementations during UI redesign.
- Review extension code, publisher trust, and content authorization before enabling a repository. Do not silently install arbitrary third-party executable plugins; retain explicit approval and review updates.
- UI redesign, account integration, admin controls and release checks are subsequent implementation work. No APK has been built at this stage.

## Phase 2

- Default dark palette uses black surfaces and red branding; the mobile hero header has a compact brand label and smaller action area. Existing navigation and player behavior remain intact.
- Both Android manifest-loading paths validate manifest version 1, a maximum of 10 plugin lists, and HTTPS list URLs. This is format validation, not an authenticity or content-rights audit.
- The supplied CNC manifest was observed with version 1 and one HTTPS plugin-list URL. It has not been preinstalled or enabled because publisher trust and content authorization remain unverified. The existing manual repository import remains available.
- Full home category redesign, branding assets, TV layout and release verification remain outstanding.

## Phase 3

Mobile fixed Home/Movie/Indian/Asian/Anime/Western tabs route to already enabled providers matching their declared media types or languages. Region tabs use provider-language heuristics, not title country metadata. No matching provider leaves current selection untouched. Selecting Home clears the category and returns to the current provider's homepage. Mixed provider feeds are not individually filtered by title, and this is not yet a unified multi-provider catalogue. TV layout is unchanged. Build/runtime verification is pending.

## Phase 3 correction

The mobile category bar now has exactly Home, Movie, Series, Anime. Series matches TV series and Asian drama provider capabilities. Removed Indian, Asian and Western tabs and language-based routing. Provider-level matching remains distinct from filtering each title. No build was requested.

## Phase 3 category update

Final requested mobile tab order: Home, Movie, Series, Anime, Asian. Asian matches providers declaring AsianDrama. Existing Series mapping is retained. No APK build requested.

## Phase 4

Mobile bottom navigation uses Home, Downloads, My List and Profile; Profile opens existing settings until the profile screen is redesigned. Global search is a fixed Home action and search deep links navigate directly. Existing TV rail menu is untouched. The mobile hero uses a single title and hides the logo/tags, poster titles and row headings are compact, and the detail title is one line. No player, Firebase, extension activation, or release changes. Runtime and compile checks remain outstanding.

## Phase 5

Mobile Details uses a larger backdrop, collapsible four-line synopsis, hidden cast section and compact episode typography. Mobile player controls use a smaller play/pause icon and scrubber, a clearer progress bar and explicit source/quality and audio/track labels. Existing controls, click handlers, source selection, playback and TV player layout are retained. No build or runtime verification was performed.

## Phase 6 — shared episode playback host

On phone Details, the normal in-app Play action now opens the existing GeneratorPlayer as one child fragment. The mini/fullscreen action resizes the parent host and hides/shows surrounding details without replacing that child or invoking loadLinks/loadLink. Phone trailer initialization is skipped to avoid parallel playback. TV and standalone playback remain on the existing navigation path. Back from fullscreen collapses the same host; closing inline playback removes the child. Rotation, state restoration, errors, audio/subtitle continuity and UI compatibility require compile and device verification. This is not an autoplay-on-open change; existing Play/auto-resume actions are routed to inline playback.

## Phase 7

Phone search suggestions are disabled and their visibility guarded; search submission, provider filtering and history remain intact. Mobile search layout uses a compact black header with a weighted search field. Phone downloads hide the large storage panel, show a Downloads heading and retain existing progress, queue and deletion behavior. Profile/Settings gets a heading and local profile presentation in XML and Compose. No new authentication, Firebase, device limits or download engine changes. No build/runtime validation performed.

## Phase 8

Firebase Auth and Realtime Database SDKs, a launcher login gate, email/password sign-in and sign-up, Firebase anonymous guest authentication, Compose profile sign-out, and a one-shot authenticated startup notice/minimum version reader were added. Firebase configuration is deliberately absent. Unconfigured debug builds may use local profiles; unconfigured release launches are blocked. Updates open this fork's release page; no automatic APK installer or backend-enforced device limits are implemented. See docs/cineflix-firebase.md. Existing production CineFlix backend is untouched. Compile/runtime and security testing remain pending.

## Phase 9

Added optional device registration client and Profile management dialog, plus undeployed authenticated/App Check protected Firebase callable functions with atomic per-account registration quotas (two mobile and one TV). This is inventory only: removal is not remote logout or access revocation. Startup calls require publicConfig.devicesEnabled=true. TV title, synopsis and seekbar presentation refined without changing remote navigation. TV QR pairing is specified in backend/firebase/README.md but intentionally not implemented or enabled. App Check, Firebase deployment, tests and actual device access controls remain pending.

## Phase 10

Staged gated TV pairing client and server, phone approval and QR containing a public code, email verification prompt, one-time exchange, server registration quota, rate limits and expiry cleanup. Firebase configuration and App Check remain release blockers. Static audit is scoped to the added auth/device/player paths, not a complete repository security or compile audit. No APK or deployment.

## Minimum Android version correction

Per the user's explicit direction, the shared minimum SDK is now API 24 (Android 7.0). Restored Firebase BoM 35.3.0, which is listed in the official Android release notes (https://firebase.google.com/support/release-notes/android). This supersedes the earlier API 23 compatibility pin. Player lifecycle fixes and existing features remain unchanged. No APK build or compile verification performed.

## Mobile repository and Home improvements

The phone extension setup offers an explicit CNC repository import with a trust prompt; manifest format was checked against the user-provided URL. No automatic extension installation, provider code audit, playback validation, or change to the prebuilt repository list. Phone Home category selection prefers an already compatible provider and filters titles by their declared TvType, including pagination and hero candidates. The provider still determines which catalog is available; no global aggregation or inference for missing type metadata. Publish mobile catalog rows before hero detail loads, deduplicate pagination, guard stale results and repeated hero expansion, and correct wrapped repository URL normalization. Shared setup sizing and shared pagination safety fixes also benefit upstream layouts; no TV-specific feature changes. Compile/runtime and performance measurements pending. No APK build.

## Launch branding and release preparation

Reused the existing CineFlix mobile launcher artwork from itsmebrow/Cineflix (read only), with fork-specific resource names to avoid debug/prerelease overrides. Android 7+ launcher uses vector fallback or adaptive icon; Android 13+ monochrome icon provided. The launcher uses AndroidX SplashScreen and a short exit fade, without an artificial startup delay or extra poster screen. Other activities use a plain black window background rather than repeated logo splash. Existing account flow, package, player and TV-specific layouts/pairing are unchanged. The upstream TV banner is retained. Release preparation checklist is in docs/cineflix-release-checklist.md; no build or release triggered.

## Independent build preparation

Added a dedicated opt-in StableDebug workflow and optional variant-specific Firebase configuration generation. No upstream signing credentials or release publication. No APK build requested or started; the next explicitly authorized build can use a development-branch commit with [build-debug]. Actual compilation, SDK dependency resolution, configured cloud authentication and device checks remain outstanding.

## Online admin foundation

Independent static admin dashboard, server-verified custom claim and App Check, validated transactional online settings, user pagination, non-admin enable/disable, and per-user device inventory. Startup maintenance handling added; notice and force update preserved. Not deployed; actual Firebase Web and Android config, App Check and administrator role setup required. No live metrics or unsupported feature toggles. No APK build triggered.

## Additional online admin controls

Added guest-login UI switch, consent-based repository recommendations and opt-in daily reported installation/account metrics using server-only Firestore records and aggregate counts. Existing guest sessions and installed extensions preserved. Requires independent project, Firestore, App Check, hosting and admin setup. Not built or deployed.

## Deployment preparation

Added separate debug/release Firebase App Check providers, early app initialization, isolated admin web build with explicit project validation and public field allowlist, Cloudflare response headers and optional Firebase Hosting configuration. No project access available; no cloud resources provisioned, no deployment, no APK build. Firebase/Firestore setup, actual web/Android credentials, admin claim and app attestation verification remain required.

## ModxFlix branding and package

User selected ModxFlix and com.modx.flix. Updated Android identity, main English display strings, admin web branding, variant match checks, prerelease updater ID, and artifact name. Firebase project cineflix-cs registered release client; database URL missing in supplied JSON. Separate debug registration and live backend configuration required. No APK built, no production signing or deployment.
