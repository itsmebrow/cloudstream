# Independent CineFlix release checklist

Status: not ready for public release. Android 7.0/API 24 minimum; separate package com.modx.flix. Existing production CineFlix is untouched.

- Verify dependency resolution, resource linking, manifest merging and Kotlin compilation on the development branch. When explicitly requested, use a debug variant (assembleStableDebug, confirmed stable and debug declarations in app/build.gradle.kts).
- Verify login gate, Firebase resource configuration, App Check, notices, update prompts, device registration and extension trust. TV pairing remains disabled until configured and verified.
- Verify Android 7 and newer devices: launch/login, Home, Search, Downloads, Details, mini/full continuity, source fallback, offline and network error recovery.
- Review upstream GPL-3.0 obligations, provide corresponding source and preserve required license notices. Verify permissions and provider/content rights.
- The inherited prerelease/archive workflows use upstream GitHub App credentials and archive repositories; do not run those for this fork. Prepare a dedicated manual workflow and independent signing key only when authorized. Do not use the original CineFlix production signing key. Confirm package and update version policy before public signing.
- First StableDebug APK compiled successfully on 1af8be693d73813150f44a912992fa43c55b7bf6 (run 51914440407). Subsequent fixes need a fresh build; no device test, Firebase deployment or public release yet.

Independent CI workflow staged: .github/workflows/cineflix-debug.yml. Only explicit workflow dispatch or a development-branch push whose head commit contains [build-debug] runs the job. No automatic release, upstream credentials, signing-key fetching or master-branch mutation. Manual dispatch requires the workflow to be available on the default branch; branch-only development can use the explicit commit marker after authorization. Optional debug Firebase configuration is documented separately.

## Final static security pass

Use the variant application ID for the external player task affinity, guard empty ClipData, clean up temporary extension download files even on failure, and avoid pre-deleting the existing plugin before replacement. Device registration kind must be a string. Exclude shared preferences from Android automatic cloud backup and device transfer to reduce credential-restoration risk; this also excludes other preferences from automatic backup, not the existing manual app backup feature. Manual backup contents still need review. Extensions run in the same app process and cannot be trusted merely because their manifest or checksum is valid. Cleartext media compatibility, exported local playback, broad inherited permissions, App Check configuration, extension trust and token isolation remain security review items. No release key created, no public signing workflow triggered, no performance measurements claimed. Final compile/runtime checks still outstanding.

## Updated debug verification

Requested a new opt-in StableDebug build of the accumulated stability, Firebase lifecycle and security corrections. Build success and actual device behavior must be verified separately. No production signing, publishing or backend deployment authorized.

## ModxFlix identity

The chosen release package is `com.modx.flix`, debug `com.modx.flix.debug`, display name ModxFlix. The separate Firebase project ID is `cineflix-cs`. The supplied Android client JSON matches release only and lacks firebase_url; create Realtime Database, download updated release JSON, and separately register the debug variant. Existing code namespace and development branch are preserved. No credentials committed and no new build or deployment performed.
