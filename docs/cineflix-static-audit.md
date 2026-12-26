# Initial static integration audit

Scope: Firebase auth, startup notice, device registration, TV pairing, mobile shared player. No build, dependency resolution, emulator, live Firebase or actual playback test.

Release blockers:
- Firebase Android configuration, verified signing and App Check provider are absent. Device functions require App Check. Pairing disabled on client and server. Firebase SDK compatibility and Android TV/Fire OS support need device verification.
- Device quotas cap registrations, not active sessions. Removal does not revoke tokens; client-declared TV classification is not authoritative. Backend resource authorization and per-device logout still need implementation.
- Native extensions run within the app process and can potentially access authentication/session data. Isolate trusted login and sensitive services or restrict to reviewed extensions before cloud-auth production use.
- The launcher login gate is not a backend authorization boundary. Review all activity/deep-link entry points, backup rules, account switching, anonymous account upgrade and email/password reset.
- Mini/full mode keeps the same child fragment while resizing its host. Verify rotation, process recreation, back dispatch, episode switch, errors, downloads, subtitles and audio tracks on real devices. Existing in-memory generator map may not survive process death; design restoration before release.
- The app still needs actual catalog/provider rights and security review, extension integration, APK signing, app icon/branding and a full compile/lint check.

## Mobile audit follow-up

- Confirmed the new navigation icons, search icon, category string resources and primary background attribute exist in the source tree.
- Firebase release notes (https://firebase.google.com/support/release-notes/android) document that BoM 35.0.0 raised the minimum Android API of the relevant SDKs to 24. Pinned its predecessor 34.19.0 to preserve the existing API 23 floor; dependency resolution and manifest merging still need compilation.
- Corrected the fork prerelease package lookup. Routed episode UI launch through the main dispatcher and rejected invalid episode indexes. Guarded nullable generator keys and invalid restored sessions, deferred closing until after the fragment transaction, and removed generator map entries when their fragment is removed. Restoring the same playback after process death remains unsupported.
- Corrected inline fullscreen UI restoration when no child player exists. No playback engine or TV-specific functionality changed.
- No build, lint, device test or measured performance benchmark. Firebase setup, App Check, extension trust and true per-device session enforcement remain pending.

## Minimum Android version correction

Per the user's explicit direction, the shared minimum SDK is now API 24 (Android 7.0). Restored Firebase BoM 35.3.0, which is listed in the official Android release notes (https://firebase.google.com/support/release-notes/android). This supersedes the earlier API 23 compatibility pin. Player lifecycle fixes and existing features remain unchanged. No APK build or compile verification performed.

## Player source and buffering audit

Fixed automatic fallback to exclude failed sources even when failed sources are visible in the manual picker; wrap to another eligible unfailed source. Guard auto-start against hidden/failed candidates and fix filtered-list indexing when copying a source URL. Close the player destination rather than the parent Details page when sources are exhausted. Cancel the previous extractor verifier when releasing playback. Clamp configured buffer durations to valid Media3 ranges and cap consecutive post-start network recovery attempts to two before fallback, resetting when playback resumes. Reject invalid playback speeds and reduce sensitive stream logging in the edited paths (not a comprehensive log audit). Existing source-priority profiles, manual track choices, bandwidth-adaptive HLS/DASH and engine remain in place; no new universal 4K-first, speed benchmark or seamless cross-source quality switching is claimed. Shared engine corrections also affect TV playback; no TV-specific layout/feature changes. Compile and device verification pending. No APK built.

## Post-build stability pass

First StableDebug build succeeded on commit 1af8be693d73813150f44a912992fa43c55b7bf6 (run 51914440407). Added a real content frame for the login gate, preserved auth completion across onStop, guarded pagination for exhausted/missing sections, cancelled Home load jobs when the ViewModel is cleared, and guarded episode source/subtitle callbacks by request instance. These are static corrections; the successful APK predates them. No new build triggered and no Firebase project or production settings changed. Runtime verification pending.

## Firebase startup delivery

Foreground lifecycle and authenticated UID guards added to startup config delivery; forced update prioritized. Example config and documentation updated. No new features, cloud deployment, or APK build; compile and live auth/notice/update tests pending.
