# Initial static integration audit

Scope: Firebase auth, startup notice, device registration, TV pairing, mobile shared player. No build, dependency resolution, emulator, live Firebase or actual playback test.

Release blockers:
- Firebase Android configuration, verified signing and App Check provider are absent. Device functions require App Check. Pairing disabled on client and server. Firebase SDK compatibility and Android TV/Fire OS support need device verification.
- Device quotas cap registrations, not active sessions. Removal does not revoke tokens; client-declared TV classification is not authoritative. Backend resource authorization and per-device logout still need implementation.
- Native extensions run within the app process and can potentially access authentication/session data. Isolate trusted login and sensitive services or restrict to reviewed extensions before cloud-auth production use.
- The launcher login gate is not a backend authorization boundary. Review all activity/deep-link entry points, backup rules, account switching, anonymous account upgrade and email/password reset.
- Mini/full mode keeps the same child fragment while resizing its host. Verify rotation, process recreation, back dispatch, episode switch, errors, downloads, subtitles and audio tracks on real devices. Existing in-memory generator map may not survive process death; design restoration before release.
- The app still needs actual catalog/provider rights and security review, extension integration, APK signing, app icon/branding and a full compile/lint check.
