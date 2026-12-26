# Independent CineFlix Firebase setup

Do not reuse the existing production project or service-account keys. Create a separate Firebase project, register the Android variants (release application ID com.modx.flix; inspect build type/flavor suffixes for other variants), and enable Email/Password and Anonymous authentication. Configure password policy, abuse protection, and quotas.

The app uses Firebase's default resource-based initialization. Supply a local app/src/main/res/values/cineflix_firebase_config.xml (or variant-specific resources) using the Firebase Android app's real public client identifiers:

```xml
<resources>
    <string name="google_app_id" translatable="false">YOUR_ANDROID_APP_ID</string>
    <string name="google_api_key" translatable="false">YOUR_PUBLIC_CLIENT_API_KEY</string>
    <string name="project_id" translatable="false">YOUR_PROJECT_ID</string>
    <string name="firebase_database_url" translatable="false">YOUR_HTTPS_DATABASE_URL</string>
    <string name="gcm_defaultSenderId" translatable="false">YOUR_PROJECT_NUMBER</string>
</resources>
```

These are placeholders, not active configuration. Alternatively wire the official Google services Gradle plugin and variant-matched google-services.json; do not use both approaches. Do not add admin keys or passwords. Unconfigured debug builds use local profiles; unconfigured release launcher is blocked. Verify SDK compatibility on Android 24+ and TV hardware.

## Realtime Database

Deploy reviewed rules to the NEW project only. Start with denied client writes:

```json
{
  "rules": {
    ".read": false,
    ".write": false,
    "publicConfig": {
      ".read": "auth != null",
      ".write": false
    }
  }
}
```

Trusted admin backend or Firebase console sets publicConfig, e.g. {"minimumVersionCode":0,"notice":{"id":"welcome-1","enabled":false,"message":""}}. Change notice id for a new notice. This is a one-shot client startup read; a failed read allows offline use, so the update screen is not a server-side access control. No remote APK URL is accepted. It opens the fork's release page.

## Remaining

Device registration and TV pairing have draft client/server implementations (see backend/firebase/README.md); neither is deployed or verified. Device revocation, verified sessions, account upgrade from anonymous, email verification/reset, admin UI, actual release signing/installation and security/runtime tests remain pending. Do not put service account credentials in the APK. Extensions execute within the app and may access user data: audit and trust extensions before enabling them with authentication. A release requires a review of token isolation and extension privileges; this client gate alone does not protect backend resources. No production deployment occurred.

## Debug CI configuration

The independent debug workflow can optionally read repository Actions secret CINEFLIX_DEBUG_FIREBASE_JSON, containing the standard Firebase Android google-services.json for com.modx.flix.debug. The workflow generates variant-specific client resources from the matching client only. Do not provide any service account JSON, private key or admin credential. If absent, the debug variant runs without a cloud session using the previously implemented local profile fallback. Production configuration and App Check are still separate, unverified tasks.

## Startup delivery

Read publicConfig once per MainActivity creation for the current authenticated UID. Deliver only when the host is resumed and the UID still matches. Release minimum-version enforcement takes priority over notice and device registration. A failed database read remains fail-open, and debug builds intentionally skip forced updates. This is not a server-side access control. Example initial configuration: backend/firebase/publicConfig.example.json (copy its publicConfig child to /publicConfig in the independent Firebase project). No project has been provisioned, no client configuration installed, and no database rules deployed in this pass.

## ModxFlix identity

The chosen release package is `com.modx.flix`, debug `com.modx.flix.debug`, display name ModxFlix. The separate Firebase project ID is `cineflix-cs`. The supplied Android client JSON matches release only and lacks firebase_url; create Realtime Database, download updated release JSON, and separately register the debug variant. Existing code namespace and development branch are preserved. No credentials committed and no new build or deployment performed.
