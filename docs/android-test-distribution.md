# Android test distribution

ChefSpeak uses Firebase App Distribution for private Android testing before a Play Store release. APK distribution does not require a Play Console account. iOS simulator builds are not distributed through this Android pipeline.

## Tester experience

1. Accept the Firebase invitation using the Google account that was added as a tester.
2. Open the tester link on the Android phone and follow Firebase's installation instructions. Android may ask for permission to install apps from that source.
3. For subsequent builds, open the Firebase new-build email and approve the update installation. The pipeline does not install updates silently or add an in-app update prompt.

The same app ID and signing key let Android update the existing test app while retaining its data. An older APK signed with a different key cannot be updated in place. Firebase releases are available for 150 days; expired releases do not uninstall an already installed app.

## Maintainer setup

Firebase project: `chefspeak-599e8` (`432936353340`). Android app: `1:432936353340:android:8307e84b604edd4f05cd39`.

Configure these before pushing the workflow changes:

- Keep the existing `MOBILE_ENV_LOCAL`, `ANDROID_GOOGLE_SERVICES_JSON`, and `IOS_GOOGLE_SERVICE_INFO_PLIST` repository secrets.
- Store the persistent Android debug keystore as the encrypted repository secret `ANDROID_DEBUG_KEYSTORE_BASE64`. Keep the key out of Git. The workflow restores it into a temporary file explicitly selected by Gradle. The current test key's SHA-1 is `B2:8F:A1:44:4A:66:04:E0:67:42:7F:66:A2:06:6D:76:A9:24:60:8E`; the Firebase Android Google sign-in configuration must match it. This is a development key, not a Play release key.
- Create a dedicated upload service account with the `roles/firebaseappdistro.admin` role in this project.
- Configure Google Cloud Workload Identity Federation for GitHub Actions. Restrict the provider to repository ID `1024886626`, owner ID `155648264`, ref `refs/heads/main`, and workflow `dhanunjay1729/chefspeak-2.0/.github/workflows/mobile-build.yml@refs/heads/main`. Grant that repository principal `roles/iam.workloadIdentityUser` on the upload service account.
- Set repository variables `FIREBASE_WORKLOAD_IDENTITY_PROVIDER` to the provider resource name and `FIREBASE_DISTRIBUTION_SERVICE_ACCOUNT` to the service account email. These identifiers are not secret keys. Authentication uses short-lived credentials; do not store a personal Firebase token or service account private key.
- Store the intended Google account email in the encrypted repository secret `FIREBASE_ANDROID_TESTER`. Firebase emails that tester directly.

## Build and release

Push a reviewed change to `main`, or manually run `Mobile builds` on that branch. The retained `mobile-android-ios` branch builds without uploading to Firebase. Android tests, dashboard browser checks, web/native sync, and APK compilation run before upload. The iOS simulator job runs independently. Failed Android checks prevent distribution.

CI uses version code `1000 + GITHUB_RUN_NUMBER` and version name `1.0.<run number>`. Keep this workflow's run sequence when moving the pipeline; Android rejects installation over a higher version code. For a local versioned build:

```sh
cd android
./gradlew assembleDebug -PmobileVersionCode=1001 -PmobileVersionName=1.0.1
```

Local builds without these properties retain the development defaults (`1` / `1.0`); they cannot replace a higher-version CI app. Use the persistent test signing key for any local APK intended to update the distributed app.

The Android job checks the APK certificate, uploads directly to Firebase and includes the commit and build number in the release notes. No APK is published as a GitHub artifact. The workflow has no Play Store publishing step.

## References

- [Firebase CLI APK distribution](https://firebase.google.com/docs/app-distribution/android/distribute-cli)
- [Android tester setup](https://firebase.google.com/docs/app-distribution/get-set-up-as-a-tester?platform=android)
- [Google Cloud federation for deployment pipelines](https://cloud.google.com/iam/docs/workload-identity-federation-with-deployment-pipelines)
