# CineFlix development

This independent CloudStream-based Android project uses application ID `com.simple.cineflix.cs`. Keep the upstream Kotlin namespace for source and extension compatibility. Preserve the GPL-3.0 license and upstream attribution. Publish corresponding source with distributed builds.

## Integration boundaries

- The legacy CineFlix apps, keys, Firebase, and deployment repositories are not changed.
- APK updates use this fork's release repository, not upstream releases. Configure an independent signing and release workflow before distribution.
- Preserve the existing extension manager, playback, search, download, and TV implementations during UI redesign.
- Review extension code, publisher trust, and content authorization before enabling a repository. Do not silently install arbitrary third-party executable plugins; retain explicit approval and review updates.
- UI redesign, account integration, admin controls and release checks are subsequent implementation work. No APK has been built at this stage.
