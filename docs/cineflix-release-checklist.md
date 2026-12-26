# Independent CineFlix release checklist

Status: not ready for public release. Android 7.0/API 24 minimum; separate package com.simple.cineflix.cs. Existing production CineFlix is untouched.

- Verify dependency resolution, resource linking, manifest merging and Kotlin compilation on the development branch. When explicitly requested, use a debug variant (assembleStableDebug if the stable flavor is present; confirm actual Gradle task first).
- Verify login gate, Firebase resource configuration, App Check, notices, update prompts, device registration and extension trust. TV pairing remains disabled until configured and verified.
- Verify Android 7 and newer devices: launch/login, Home, Search, Downloads, Details, mini/full continuity, source fallback, offline and network error recovery.
- Review upstream GPL-3.0 obligations, provide corresponding source and preserve required license notices. Verify permissions and provider/content rights.
- The inherited prerelease/archive workflows use upstream GitHub App credentials and archive repositories; do not run those for this fork. Prepare a dedicated manual workflow and independent signing key only when authorized. Do not use the original CineFlix production signing key. Confirm package and update version policy before public signing.
- No APK built, no test run, no Firebase deployed, no release published.
