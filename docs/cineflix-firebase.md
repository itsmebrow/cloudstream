# Independent CineFlix Firebase setup

Do not reuse the existing production project or service-account keys. Create a separate Firebase project, register the Android variants (release application ID com.simple.cineflix.cs; inspect build type/flavor suffixes for other variants), and enable Email/Password and Anonymous authentication. Configure password policy, abuse protection, and quotas.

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

These are placeholders, not active configuration. Alternatively wire the official Google services Gradle plugin and variant-matched google-services.json; do not use both approaches. Do not add admin keys or passwords. Unconfigured debug builds use local profiles; unconfigured release launcher is blocked. Verify SDK compatibility on Android 23+.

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

Server-side device registration, limits, revocation, verified sessions, account upgrade from anonymous, email verification/reset, admin UI, actual release signing/installation and security/runtime tests remain pending. Do not put service account credentials in the APK. Extensions execute within the app and may access user data: audit and trust extensions before enabling them with authentication. A release requires a review of token isolation and extension privileges; this client gate alone does not protect backend resources. No production deployment occurred.

Scope: Android Mobile only. No TV pairing or TV-specific registration. The mobile registration backend is optional and undeployed.
