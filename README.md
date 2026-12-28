# Lia & Jarvis AI Assistant (Android App)

একটি আধুনিক **Kotlin + Jetpack Compose + Material 3** Android অ্যাপ যার মধ্যে একসাথে দুটি AI অ্যাসিস্ট্যান্ট আছে: **Lia (লিয়া)** ও **Jarvis (জার্ভিস)**।

## মূল ফিচারসমূহ
- **Dual Persona Switching:** এক অ্যাপেই `Lia` ↔ `Jarvis` (ট্যাপ বা ভয়েস কমান্ড `"Jarvis আসো"` / `"Lia আসো"`)।
- **৬টি মোড:** Companion (গার্লফ্রেন্ড/কেয়ারিং), Assistant, Best Friend, Study Tutor, Coder, Wellness।
- **Always-On Voice Mode:** `AssistantForegroundService` + `WakeLock` দিয়ে একবার ON করলে বন্ধ না করা পর্যন্ত শুনতে ও কথা বলতে থাকে (লক স্ক্রিনেও ইন্টারঅ্যাক্টিভ)।
- **Voice & Mobile Control:** অ্যাপ খোলা, ওয়েবসাইট খোলা, ইউটিউবে গান চালানো, Play Store খোলা, ফ্ল্যাশলাইট টগল, ভলিউম কন্ট্রোল, ইন্টারনেট Quick Panel।
- **Scheduled Messaging & Reply Reader:** রাত ১২টায় বা যেকোনো সময়ে `AlarmManager` দিয়ে মেসেজ শিডিউল + `NotificationListenerService` দিয়ে আসা রিপ্লাই পড়ে শোনানো।
- **Live Camera Vision:** `CameraX` ফ্রন্ট/ব্যাক ক্যামেরা প্রিভিউ + অনলাইনে Gemini Multimodal API ও অফলাইনে লোকাল লাইটিং অ্যানালাইসিস।
- **Avatar Gallery:** ৭টি কাস্টম পোর্ট্রেট ও লাইভ অ্যানিমেটেড অবতার (মেয়ে, ছেলে ও Live AI Core) + গ্যালারি থেকে নিজস্ব ছবি যোগ করার সুবিধা।
- **Online + Offline Hybrid Brain:** ইন্টারনেট ও Gemini API Key না থাকলেও অফলাইনে বাংলা ও ইংরেজি কমান্ড ও কথোপকথন কাজ করে।

## Android OS সিকিউরিটি নোট
1. **ভয়েস দিয়ে PIN/Password লক খোলা:** Android OS কোনো সাধারণ অ্যাপকে লক স্ক্রিন বাইপাস করতে দেয় না। তবে `showWhenLocked` থাকার ফলে ফোন লক থাকলেও Lia/Jarvis লক স্ক্রিনের উপরেই চালু থাকবে ও কথা বলবে।
2. **সরাসরি Mobile Data / Wi-Fi টগল (Android 10+):** OS এটি ব্লক করে। তাই অ্যাপটি নেটিভ `Internet Connectivity Quick Panel` খুলে দেয়।
3. **সাইলেন্ট অ্যাপ ইনস্টল:** OS অনুমতি দেয় না। তাই অ্যাপটি সরাসরি Play Store পেজ খুলে দেয়।

## Setup Instructions
1. `app-debug.apk` ফোনে ইনস্টল করো।
2. অ্যাপ খুলে **Setup** ট্যাবে যাও:
   - Microphone, Camera, Notifications, Exact Alarm অনুমতি দাও।
   - (ঐচ্ছিক) WhatsApp সেন্ড অটোমেশনের জন্য **Accessibility Service** চালু করো।
   - (ঐচ্ছিক) ইনকামিং রিপ্লাই পড়ে শোনানোর জন্য **Notification Reply Reader** চালু করো।
   - (ঐচ্ছিক) গভীর AI কথোপকথন ও Camera Vision-এর জন্য নিজের **Gemini API Key** বসাও।

## Build from Source
```bash
gradle --no-daemon assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`
