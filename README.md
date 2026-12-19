# AEGIS // SilentPulse — Silent Emergency Safety Companion


live apk file in drive :https://drive.google.com/file/d/1qb_akvD_JedDOduodWpXIgj5TJujKtit/view?usp=sharing

<img width="720" height="1612" alt="image" src="https://github.com/user-attachments/assets/57581c44-5424-45d4-a169-6e683c19d3a2" />


**Hackathon:** Code Variant — *Protocol 03: Hostile Takeover* (Challenge ID: `CV-P03-005`)  
**Team:** Team Hashing Protocol 3

> **Safety & Compliance Notice:** This is a hackathon prototype built strictly for demonstration with consenting test contacts and simulated dispatch. It **never** dials `112`, `911`, or any real emergency service.

---

## Core Capabilities

- **3-Step Guided Setup:** Consent & permissions → Profile, custom Safe/Duress PINs & Medical ID → Trusted Safety Circle setup before launching the shield.
- **Discreet Multi-Modal Triggers:**
  - Real `SensorManager` **3x Shake detection** with live G-force sparkline and **false-drop suppression**.
  - **Hindi & English Voice Trigger** (`"Bachao"`, `"बचाओ"`, `"Madad"`, `"Help"`) with on-device acoustic shout fallback.
  - **Hold for SOS** tactile 1-second press-and-hold trigger.
- **Anti-Coercion Duress PIN & Calculator Disguise:**
  - **Safe PIN** genuinely cancels a false alarm.
  - **Duress PIN** displays `"Alert Cancelled ✓"` and switches into a **working Calculator**, while silently firing a `DURESS_COERCED` SOS.
  - Secret calculator trigger (`911=`) fires silent SOS; visible `‹ Back` button, system Back gesture, or `<SafePIN>=` exits disguise.
- **5-Second Silent Countdown & Discreet Confirmation:**
  - Fires SOS automatically after 5 seconds and shows a discreet local confirmation (`"Alert sent to <Contact Name>"`).
- **Journey Check-In:** Interactive route view, live ETA + `+10 min` extension, `"I've arrived"`, and automatic countdown if ETA is missed.
- **Guardian Mode & 10-Second Backup Escalation:**
  - Live route map card, `"I am responding"` accountability button, explicit `Response ≠ Safety Confirmed` rule, **10-second SLA auto-escalation** to Backup Guardian, attached Medical ID, 8-sec consent audio clip playback, `Call`, `SMS`, and `WhatsApp` contact actions.
- **Local Privacy Vault:** Contacts, PINs, and Medical Notes encrypted locally using **AndroidKeyStore AES-256-GCM**.

---

## Google Play Protect Compliance & APK Builds

Under **Google Play Protect's Enhanced Fraud Protection**, APKs sideloaded via browsers or messaging apps (e.g., WhatsApp) that declare sensitive SMS permissions (`SEND_SMS` / `READ_SMS` / `RECEIVE_SMS`) are automatically blocked on Android 13+ devices. To follow Play Protect guidelines while supporting live stage demos, `AEGIS-Android` provides two build flavors:

1. **`AEGIS-SilentPulse.apk` (`playSafe` flavor — Default for Sideload / Sharing):**
   - Omits restricted `SEND_SMS` and `usesCleartextTraffic` flags to comply with Google Play Protect guidelines.
   - Uses safe OS intents (`ACTION_SENDTO` SMS composer, WhatsApp, Dialer) and HTTPS/LAN War-Room sync.
2. **`AEGIS-USB-AutoSMS.apk` (`usbAutoSms` flavor — USB / ADB Stage Demo Only):**
   - Adds `SEND_SMS` (`SmsManager.sendMultipartTextMessage`) for zero-touch automatic carrier SMS during local USB/`adb` demos.
   - Install via USB (`adb install -r AEGIS-USB-AutoSMS.apk`) rather than messaging-app sideloading.

---

## Repository Structure

```text
├── AEGIS-Android/                  # Native Android Studio project (Kotlin + Jetpack Compose)
├── AEGIS-Backend/                  # Node.js live tracking server (/alert, /location, /track/:id)
├── AEGIS-SilentPulse.apk           # Play-Protect-safe signed Release APK
├── AEGIS-USB-AutoSMS.apk           # USB-install signed Release APK with auto background SMS
├── KAVACH_SilentPulse_Blueprint.md # Product & architecture blueprint
└── KAVACH_SilentPulse_Blueprint.pdf
```

---

## Quick Start

### 1. Native Android App (`AEGIS-Android/`)
1. Open the **`AEGIS-Android`** subfolder directly in **Android Studio** (`File → Open → AEGIS-Android`).
2. Connect an Android phone via USB (with USB Debugging ON) or Wireless Debugging.
3. Click **▶ Run** *(or install `AEGIS-SilentPulse.apk` directly)*.

### 2. Optional 2-Device Live Web Map (`AEGIS-Backend/`)
```bash
cd AEGIS-Backend
node server.js
```
Enter your laptop's LAN IP in the app's **Profile → 2-Device Live War-Room Sync (Port 3001)** to stream live SOS alerts and GPS breadcrumbs to `http://localhost:3001/track/<alertId>`.
