# Google Play Store Export & Release Guide for EPK Keyboard

This guide provides step-by-step instructions to sign, export, and publish the **EPK Keyboard** app to the Google Play Store.

---

## 1. Release Signing Setup

Google Play requires all Android App Bundles (`.aab`) to be signed with a release key.

### Step 1.1: Generate a Keystore (if you don't already have one)
Run the following command in your terminal/command prompt:

```bash
keytool -genkey -v -keystore app/release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias epkkeyboard
```
*Keep your keystore file (`release.jks`) and passwords in a safe place. If lost, you won't be able to update your app on Google Play.*

### Step 1.2: Create `keystore.properties`
In the root directory of your project, copy `keystore.properties.example` to `keystore.properties` and update the values:

```properties
storeFile=app/release.jks
storePassword=YourKeystorePassword
keyAlias=epkkeyboard
keyPassword=YourKeyPassword
```

*Note: `keystore.properties` and `*.jks` are automatically ignored by Git to prevent committing credentials.*

---

## 2. Exporting the Release App Bundle (.aab)

Google Play Store requires new apps to be submitted as an **Android App Bundle (`.aab`)**.

### Method A: Command Line (Gradle)
Run the following command in your project root:

```bash
./gradlew :app:bundleRelease
```
*(On Windows PowerShell: `.\gradlew :app:bundleRelease`)*

The generated `.aab` file will be located at:
`app/build/outputs/bundle/release/app-release.aab`

### Method B: Android Studio IDE
1. Open the project in Android Studio.
2. From the top menu, select **Build > Generate Signed Bundle / APK...**
3. Choose **Android App Bundle** and click **Next**.
4. Select your keystore path, alias, and passwords.
5. Select **release** build variant and click **Create**.

---

## 3. Google Play Console Setup

### Step 3.1: Create App Listing
1. Go to [Google Play Console](https://play.google.com/console).
2. Click **Create app**.
3. Fill in basic details:
   - **App name**: EPK Keyboard
   - **Default language**: English (or Karen/Burmese)
   - **App or game**: App
   - **Free or paid**: Free

### Step 3.2: Keyboard Privacy Policy & Data Safety
Because EPK Keyboard is an Input Method Editor (IME), Google Play requires a **Privacy Policy**:
- **Privacy Policy URL**: Provide a valid web URL stating that EPK Keyboard operates entirely offline/locally and does **not** collect or transmit keystrokes or user typing data.
- **Data Safety Questionnaire**:
  - Does your app collect or share any of the required user data types? Select **No** (if no telemetry or user data collection is performed).

### Step 3.3: Content Rating & Target Audience
1. Complete the **Content Rating** questionnaire (standard keyboard, suitable for all ages).
2. Set **Target Audience** (e.g., 13+ or All Ages).

### Step 3.4: Upload App Bundle
1. Go to **Testing > Production** (or **Internal testing** for test releases).
2. Create a new release.
3. Upload `app-release.aab`.
4. Enter release notes (e.g., "Initial release of EPK Keyboard with Eastern Pwo, Western Pwo, S'gaw Karen, Burmese, and English support.").
5. Save and Review Release.

---

## 4. Version Updates (for Future Releases)

When uploading an updated version to Google Play Store, increase `versionCode` and update `versionName` in `app/build.gradle.kts`:

```kotlin
defaultConfig {
    applicationId = "com.EPKUT.epkkeyboard"
    minSdk = 24
    targetSdk = 37
    versionCode = 2 // Increment by 1 for each new release
    versionName = "1.0.1" // Display version string
    ...
}
```
