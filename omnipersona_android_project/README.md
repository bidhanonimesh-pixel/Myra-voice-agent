# OmniPersona AI — Full Android (Kotlin + Java) & Python Server Project

এই প্রজেক্টে তোমার **OmniPersona AI** অ্যাপটিকে একটি পূর্ণাঙ্গ **Android OS-Level AI Agent** এবং রিয়েল-টাইম **Python WebSocket Server** হিসেবে চালানোর সম্পূর্ণ স্টার্টার সোর্স কোড আছে।

## ফোল্ডার কাঠামো
- `android/app/src/main/AndroidManifest.xml` — সকল পারমিশন, Foreground Service (`microphone`, `mediaProjection`), AccessibilityService, Overlay, এবং Custom Keyboard ডিক্লারেশন।
- `android/app/src/main/java/com/omnipersona/ai/MainActivity.kt` — মেইন Kotlin অ্যাপ, পারমিশন রিকোয়েস্টার ও ব্যাকগ্রাউন্ড সার্ভিস কন্ট্রোলার।
- `android/app/src/main/java/com/omnipersona/ai/service/LiveVoiceForegroundService.kt` — অ্যাপ মিনিমাইজ বা অন্য অ্যাপে থাকলেও হ্যান্ডস-ফ্রি লাইভ ভয়েস চ্যাট চালু রাখার সার্ভিস।
- `android/app/src/main/java/com/omnipersona/ai/service/FloatingOrbOverlayService.kt` — যেকোনো অ্যাপের ওপরে ভাসমান গ্লোয়িং AI বল/অর্ব (Overlay Window)।
- `android/app/src/main/java/com/omnipersona/ai/service/OmniAccessibilityService.kt` — স্ক্রিনের টেক্সট পড়া, ক্লিক, স্ক্রল এবং যেকোনো ইনপুট বক্সে AI দিয়ে টাইপ করা।
- `android/app/src/main/java/com/omnipersona/ai/service/OmniCallService.kt` — কল রিসিভ/ইগনোর ব্রিজ (TelecomManager)।
- `android/app/src/main/java/com/omnipersona/ai/service/OmniKeyboardService.java` — Java-তে লেখা কাস্টম AI কিবোর্ড সার্ভিস।
- `server/main.py` — Python FastAPI + WebSocket রিয়েল-টাইম সার্ভার (লাইভ ভয়েস, স্ক্রিন ভিশন, Gemini/OpenRouter/Anthropic রাউটিং, সেলফ-ইভোলিউশন প্যাচ স্টোরেজ)।

## যেভাবে চালাবে
### ১. Python সার্ভার
```bash
cd server
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8000 --reload
```

### ২. Android অ্যাপ
প্রজেক্টটি এখন সরাসরি Android Studio-তে `android/` ফোল্ডার থেকে খোলা যায়. অ্যাপে voice control ও প্রয়োজনীয় permission setup-এর dashboard আছে; voice চালু করতে microphone permission শুধু Start listening চাপার পর চাওয়া হয়. লোকালে debug APK বানাতে:
```bash
cd android
gradle assembleDebug
```
APK-টি `android/app/build/outputs/apk/debug/app-debug.apk`-এ তৈরি হবে.

GitHub Actions-এ `android/`-এর build ফাইল বা source পরিবর্তনের push/pull request হলে APK build চলে. Actions-এর **Build Android APK** workflow-টিও হাতে চালানো যায়; সফল build-এর APK-টি `omnipersona-debug-apk` artifact হিসেবে ডাউনলোড করা যাবে.

সার্ভার URL (`ws://YOUR_SERVER_IP:8000/ws/live`) `LiveVoiceForegroundService.kt`-এ বসাও. ফোনে অ্যাপ রান করে Settings থেকে **Accessibility**, **Display over other apps**, **Microphone**, **Notification**, ও **Default Keyboard** অনুমতি চালু করো।

> **নিরাপত্তা নোট:** সার্ভার ও ফোনের মধ্যে API কি কখনো পাবলিক রিপোজিটরিতে হার্ডকোড কোরো না। `.env` ফাইলে তোমার Gemini / OpenRouter / Anthropic কি রাখো।
