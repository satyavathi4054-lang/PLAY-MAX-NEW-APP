# Firebase catalogue integration

This branch connects the Android client to the existing PLAY MAX Firebase project and reads the same Firestore collection used by `PLAY-MAX-ADMIN-NEW`.

## Firebase setup required

1. The existing `app/google-services.json` is reused for Android package `com.playmax.app`.
2. In Firebase Console → Authentication → Sign-in method, enable **Anonymous** sign-in. The consumer app uses an anonymous Firebase user for catalogue reads; Admin login remains unchanged in the Admin app.
3. Confirm Firestore rules allow authenticated users to read published documents in `content`. Do not allow client writes from the consumer app. Keep writes restricted to the Admin app's authorized accounts.
4. The app reads `content` and maps title, year, genre, poster, banner, stream URL and description. Series are included in the same collection, matching the Admin app's existing data model.

## TMDb

TMDb search and metadata enrichment already run in the Admin app. The Admin app stores poster/banner URLs, title details and other selected metadata in Firestore. The consumer app should consume those saved fields instead of embedding the Admin app's TMDb API key in a public Android APK. This avoids copying a credential into the consumer app.

## Verification status

This change has not yet been built or run on a device. A Gradle build and Firebase Console rules/authentication verification are still required before release.
