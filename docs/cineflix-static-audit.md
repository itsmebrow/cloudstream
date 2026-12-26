# Initial mobile integration audit

Scope: Firebase auth, startup notice, mobile device registration and shared mini/full player. TV-specific additions have been removed; upstream compatibility is unchanged.

- Firebase configuration, SDK resolution, App Check, signing, and backend deployment remain unverified.
- Two-mobile registration quota is inventory, not session enforcement. Remote logout is not implemented.
- Review extension privileges and auth isolation, launcher/deep-link paths, backup, account switching and email reset.
- Verify mini/full playback continuity, rotation, lifecycle, back navigation, episodes and audio/subtitles; generator restoration after process death remains a risk.
- Full compile/lint, performance testing, provider review, and release checks remain outstanding. No APK built.
