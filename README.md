# MECHGO TN

MECHGO TN is an Android vehicle-service booking app built with Kotlin, Jetpack Compose, Firebase Authentication, and Cloud Firestore.

## Included flows

- Email/password customer and mechanic registration and login.
- Customer requests for bike service, mechanic help, car service, EV service, breakdown help, towing, detailing, and spare parts.
- Customer booking list with live Firestore updates.
- Mechanic applications that remain pending until an admin approves them.
- Approved mechanics can see mechanic requests, claim an available job, reject a request, and move assigned work through Accepted, In Progress, and Completed.
- Admin dashboard for mechanic approval and booking status updates.
- Firestore rules that scope customer bookings to their owner and restrict mechanic job actions to approved mechanics.

The service categories share a booking form. Dispatch, maps, payments, chat, push notifications, and service-provider scheduling are not included.

## Firebase setup

1. Create or select a Firebase project and register an Android app with package name `com.mechgo.tn`.
2. Put that project's `google-services.json` in `app/`.
3. In Firebase Authentication, enable the Email/Password provider.
4. Create a Cloud Firestore database.
5. Deploy the rules in `firestore.rules` to that Firebase project. For example, use the Firebase CLI from the project directory:
   ```sh
   firebase deploy --only firestore:rules --project mechgo-tn
   ```
6. For a different Firebase project, replace `mechgo-tn` in the deploy command with that project's ID. Create the first admin account through the app. In Firebase Console or a trusted Admin SDK environment, set that account's `users/{uid}` profile field `role` to `admin`. The client app intentionally cannot grant admin access or change roles. Do not ship an admin credential in the app.
7. Sign in as admin, then approve mechanic profiles in the Admin dashboard. Until approved, mechanics cannot read mechanic requests or change booking status.

The Android Firebase config identifies the client project and is not a substitute for Firestore security rules. Never put service-account credentials in the Android app.

## Build

Open this repository in Android Studio and let it sync with the Gradle wrapper. Then run the app on an Android 7.0/API 24 or newer device or emulator.

To build a debug APK from a shell with Android SDK and Java 17 configured:

```sh
./gradlew assembleDebug
```

On Windows:

```powershell
.\gradlew.bat assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Data access notes

- Firebase Authentication owns password handling and the signed-in session.
- User profiles live at `users/{uid}`; user roles are immutable from the app.
- Booking documents carry `ownerUid`. Customers can create pending requests and read their own bookings.
- Admin status changes and mechanic approval are enforced by Firestore rules as well as the app UI.
- Mechanic applications start with `verified: false`. Only an admin can set `verified: true`.
