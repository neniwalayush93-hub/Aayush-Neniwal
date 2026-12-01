# Aayush App Store — Android APK बिल्ड और साइनिंग गाइड

यह प्रोजेक्ट पहले से एक **नेटिव Android (Kotlin + Jetpack Compose)** ऐप है (`applicationId: com.aistudio.aayushappstore.kmpqzx`)। इसमें Capacitor की आवश्यकता नहीं है।

## मुख्य प्रोजेक्ट फाइलें
- `app/build.gradle.kts` — Android SDK, Firebase/Compose निर्भरताएँ और Debug/Release Signing कॉन्फ़िगरेशन
- `settings.gradle.kts` — Gradle रिपॉजिटरी और `:app` मॉड्यूल
- `app/src/main/AndroidManifest.xml` — ऐप आइकन, नाम और इंटरनेट अनुमतियाँ
- `app/src/main/java/com/example/MainActivity.kt` — मुख्य नेविगेशन, 10 भाषाएँ और थीम सेटअप
- `app/google-services.json` — Firebase Auth & Firestore कनेक्शन
- `.github/workflows/build-apk.yml` — GitHub पर फ्री में ऑटोमैटिक APK बनाने का वर्कफ़्लो

---

## तरीका 1: AI Studio से सीधे APK डाउनलोड करें (सबसे आसान)
1. AI Studio में **Settings (⚙️) / Export** मेनू खोलें।
2. **Generate APK** पर क्लिक करें और बनी हुई `.apk` फ़ाइल डाउनलोड करें।

---

## तरीका 2: GitHub से फ्री में APK बनाएँ (बिना Android Studio के)
1. AI Studio से प्रोजेक्ट को **Push to GitHub** करें (या ZIP एक्सपोर्ट करके GitHub Repo में अपलोड करें)।
2. इस रिपॉजिटरी में मौजूद `.github/workflows/build-apk.yml` अपने-आप चल पड़ेगा।
3. GitHub में **Actions → Build Android APK** पर जाएँ और **Artifacts** से `Aayush-App-Store-debug-apk` डाउनलोड करें।

---

## तरीका 3: Android Studio में APK बनाएँ और Release के लिए Sign करें
1. प्रोजेक्ट फ़ोल्डर को **Android Studio** में खोलें और Gradle Sync पूरा होने दें।
2. **Debug APK के लिए:** **Build → Build Bundle(s) / APK(s) → Build APK(s)** चुनें।
3. **Signed Release APK के लिए:**
   - पहले अपनी Release Key बनाएँ:
     ```bash
     keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
     ```
   - फिर Android Studio में **Build → Generate Signed Bundle / APK → APK** चुनकर `my-upload-key.jks` (`upload` alias) और पासवर्ड से **release** वेरिएंट बिल्ड करें।
   - नई Key का **SHA-1 / SHA-256** (`keytool -list -v -keystore my-upload-key.jks -alias upload`) Firebase Console में जोड़ना न भूलें ताकि Google Sign-In Release APK में भी काम करे।
