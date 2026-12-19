# KAVACH // SilentPulse — Professional Product & Engineering Blueprint

**Event:** Code Variant — *Protocol 03: Hostile Takeover* (Round 2 • 6-Hour Build)  
**Challenge ID:** `CV-P03-005` — *Silent Emergency Safety Companion*  
**Version:** 1.0 (Team Alignment & Execution Spec)  
**Safety Notice:** *Prototype only — all dispatches are simulated for hackathon demonstration and never contact 112 or real emergency services.*

---

## 1. Executive Summary

**KAVACH // SilentPulse** is a mobile-first, dual-interface emergency safety companion engineered specifically for **hostile, attacker-present situations**. Unlike conventional safety apps that require unlocking a phone, holding an obvious red button, or relying on single-sensor triggers, KAVACH combines **discreet multi-modal triggering**, **on-device motion + acoustic verification**, **anti-coercion Duress PIN protection**, **working Calculator camouflage**, and a **real-time Guardian War-Room**.

### Target Users
- **Women commuters and students** traveling late or in unfamiliar transit routes.
- **Late-shift and lone workers** (office, healthcare, delivery, hospitality).
- **Trusted contacts (Safety Circle)** — family, friends, and guardians monitoring alerts.

---

## 2. Research Insights: Why Existing Safety Apps Fail

Research into personal safety systems identifies **three critical failure modes** in real-world emergencies:

1. **The Discretion vs. False-Alarm Paradox**
   - Unlocking a screen and pressing an SOS button alerts an aggressor.
   - Conversely, single-signal shortcuts (e.g., 5x power-button presses or simple phone-shake detection) fire frequent accidental alarms in pockets, bags, or buses, leading to **alert fatigue** among contacts.
2. **The "Coerced Cancel" Blind Spot**
   - Mainstream apps display an obvious countdown or active SOS screen. If an attacker forces the victim to tap "Cancel" or disable sharing, the emergency flow terminates immediately.
3. **Lack of Actionable Context & Dead-Zone Resilience**
   - A raw coordinates link alone does not tell guardians whether the victim is experiencing an active struggle, what their battery level is, what medical conditions apply, or where the nearest safe zone is—and fails when mobile data drops briefly.

---

## 3. Competitive Analysis (Market Benchmarks vs. KAVACH)

Judges will ask how KAVACH differs from **Google Personal Safety**, **Life360**, and **OK Alone**. Our positioning: *those apps are built for accidents or missed timers; KAVACH is built for hostile takeover scenarios while maintaining full baseline parity.*

| Capability | Google Personal Safety | Life360 | OK Alone | **KAVACH // SilentPulse** |
| :--- | :--- | :--- | :--- | :--- |
| **Core Baseline** | Safety Check, Live Location, Battery % | Family Circle, Location Sharing, Hold-to-SOS | Missed Check-in Escalation, Responder Ack | **Full Parity:** Circle, Journey Check-in, Live GPS + Battery %, Responder Ack |
| **Hands-Free Discreet Trigger** | 5x Power Button (high pocket false triggers) | Requires unlocking & holding visible SOS button | Timer-based (reactive after missed check-in) | **3-Way Discreet Trigger:** Motion spike + EN/HI voice codeword + wearable tap |
| **False-Alarm Control** | Single-trigger countdown | Driving/crash false positives | Escalates if timer missed in weak signal | **On-Device Sensor Fusion:** Cross-verifies Motion + Acoustic distress (%) |
| **Anti-Coercion (Duress PIN)** | None — attacker can cancel openly | None — attacker can turn off sharing | Basic worker tiers only; visible UI | **Duress PIN (`9999`) Fake-Cancel:** Shows `"Cancelled ✓"`, silently fires `DURESS_COERCED` SOS |
| **Screen Disguise** | Obvious emergency UI | Obvious map/circle UI | Obvious check-in UI | **Working Calculator Camouflage Mode** with hidden SOS sequence |
| **Dead-Zone Resilience** | Fails without live signal | Continuous GPS drain + dead-zone drop | Missed check-in false alarms | **Offline Breadcrumb Queue:** Stores GPS/events locally & auto-bursts on reconnect |
| **Guardian Context** | Map pin + battery | Location + driving status | Check-in log + ack | **War-Room:** Live trail, battery, 10s consent audio clip, Safe Zones, encrypted medical card |

---

## 4. System Workflow & Architecture

```text
[1. DISCREET TRIGGER]
  ├── Motion / Shake Spike (DeviceMotion Accelerometer + Demo Simulate)
  ├── Bilingual Voice Codeword ("Bachao" / "Help" via Web Speech API)
  └── Wearable / Pocket Tap Simulator
         │
         ▼
[2. ON-DEVICE VERIFICATION ENGINE]
  ├── Motion Score (G-force magnitude & jerk pattern)
  ├── Audio Score (Microphone dB energy + high-pitch / keyword match)
  └── Fusion Confidence (0–100%)
        ├── Low Audio + Drop Spike ──► False Alarm Suppressed (Logged locally)
        └── Verified Threat ─────────► Enters 8-Second Grace Window
         │
         ▼
[3. STEALTH COUNTDOWN & ANTI-COERCION]
  ├── Safe PIN (1234) ───► Genuine Cancel (Status: CANCELLED)
  ├── Duress PIN (9999) ─► Fake "Cancelled ✓" + Calculator Camouflage + Silent DURESS_COERCED SOS
  └── Timer Expires ─────► Silent SOS Dispatch + Calculator Camouflage
         │
         ▼
[4. REAL-TIME GUARDIAN WAR-ROOM (/track/:alertId)]
  ├── Live Interactive Map + GPS Breadcrumb Trail + Nearby Safe Zones
  ├── Battery %, Threat Verification Telemetry & Responder Acknowledgement ("On My Way")
  ├── Consent-Based 10s Audio Evidence Clip Playback
  └── Encrypted Medical Brief & Safety Circle Dispatch Log (AES-GCM unlocked on SOS)
```

---

## 5. Detailed Screen & Module Specifications

### A. Victim Companion App (Mobile-First PWA)
1. **Consent & Permissions Onboarding**
   - Clear user consent toggles for **Location**, **Microphone**, **Motion Sensors**, and **Consent-Based Audio Evidence Recording**.
   - Visible disclaimer: *Simulated prototype — does not contact 112 or real emergency services.*
2. **Silent Companion Dashboard & Live Sensor Radar**
   - Real-time **Accelerometer G-force waveform** and **Microphone dB spectrum**.
   - Live **Threat Confidence Gauge (0–100%)** showing why an event is suppressed vs. verified.
   - Controls for Shake Detection sensitivity, Hindi/English Voice Trigger, and Wearable Tap Simulator.
3. **Stealth 8-Second Countdown & Duress System**
   - Subtle haptic/visual timer with keypad:
     - `1234` (Safe PIN) → Cancels alert safely.
     - `9999` (Duress PIN) → Displays `"Alert Cancelled ✓"`, switches to Calculator UI, and silently dispatches `DURESS_COERCED`.
4. **Working Calculator Camouflage Mode**
   - Fully functional calculator (`0–9`, `+`, `-`, `×`, `÷`, `=`).
   - Secret sequence (e.g., `911=` or long-press `C`) either triggers silent SOS or exits disguise via PIN.
5. **Journey Check-In ("Safe Arrival Guard")**
   - User sets Destination + ETA (supports 15-second Demo Mode).
   - Tapping **"I'm Safe — Check In"** closes the trip; missing the deadline triggers automatic verification & escalation.
6. **Encrypted Safety Vault (`Web Crypto AES-GCM`)**
   - Stores Safety Circle (trusted contacts) and Emergency Medical Notes (blood group, allergies, emergency instructions) encrypted locally in browser storage.

### B. Guardian Live War-Room (`/track/:alertId`)
- **Live Map & Safe Zones:** Leaflet/OpenStreetMap view with live victim marker, movement trail, and nearby Safe Zones (Police Booths, Metro Stations, 24x7 Hospitals).
- **Alert Status & Telemetry:** Displays `ACTIVE SOS`, `DURESS_COERCED`, `CANCELLED`, or `RESOLVED`, along with battery %, verification reason, and offline-sync status.
- **Audio Evidence & Medical Brief:** Plays the recorded 10s consent audio clip and reveals decrypted medical notes.
- **Responder Acknowledgement:** Guardian taps **"Acknowledge — I'm Responding"**, updating the status live across connected clients.
- **Simulated Dispatch Log:** Shows formatted mock SMS/WhatsApp payload and shareable tracking URL.

---

## 6. Tech Stack & Implementation Architecture

| Layer | Technology | Purpose |
| :--- | :--- | :--- |
| **Frontend UI** | React + Vite + Tailwind CSS + Framer Motion | Fast, responsive mobile-first PWA & Guardian War-Room |
| **Mapping** | Leaflet + OpenStreetMap | Live movement trail & Safe-Zone markers (zero API-key friction) |
| **Sensors & Audio** | `DeviceMotionEvent`, `Web Audio API`, `Web Speech API`, `MediaRecorder` | Real motion/sound verification, Hindi/EN keyword, 10s audio clip |
| **Security & Storage** | `Web Crypto API (AES-GCM)` + `localStorage` | Encrypted contacts/notes + offline breadcrumb queue |
| **Backend & Sync** | Node.js + Express + `ws` (WebSockets) | Real-time 2-device sync, alert rooms, audio upload, mock dispatch |

---

## 7. 6-Hour Execution Roadmap & Team Split

| Time | Milestone | Owner | Key Deliverable |
| :--- | :--- | :--- | :--- |
| **0:00 – 0:45** | Foundation & Setup | Backend + Frontend | Express + WS server, Vite + Tailwind shell, Consent modal, `AES-GCM` vault |
| **0:45 – 2:15** | Trigger & Verification | Frontend + Sensors | Shake/motion detection, mic waveform, EN/HI codeword, Threat Fusion Gauge |
| **2:15 – 3:30** | Anti-Coercion & Core Flows | Frontend | 8s Countdown, Safe/Duress PIN, Working Calculator Camouflage, Journey Check-in |
| **3:30 – 4:45** | Guardian War-Room | Backend + Frontend | `/track/:alertId` live map, Safe Zones, audio playback, Responder Ack, Offline queue |
| **4:45 – 5:30** | Integration & Mobile QA | All | 2-device HTTPS/Wi-Fi testing, GPS fallback for indoor demo, `SIMULATED` labels |
| **5:30 – 6:00** | Pitch & Demo Rehearsal | All | Rehearse 2-minute live scenario + prepare judge Q&A |

---

## 8. Winning 2-Minute Live Demo Script

1. **Hook (15s):** Contrast existing apps (crash/timer focused) with hostile scenarios where unlocking or tapping SOS alerts the attacker.
2. **Discreet Trigger & Verification (30s):** Demonstrate false-alarm suppression on a casual shake, then trigger verified distress via Motion + `"Bachao"` / `"Help"`.
3. **Anti-Coercion WOW Moment (30s):** Show Safe PIN (`1234`) cancelling normally; re-trigger and enter **Duress PIN (`9999`)** → screen displays `"Cancelled ✓"` and morphs into a working Calculator.
4. **Guardian War-Room (30s):** On a teammate's phone/projector, show the `DURESS_COERCED` alert, live trail, Safe Zones, battery %, medical brief, 10s audio clip, and click **"Acknowledge — On My Way"**.
5. **Journey Check-In & Compliance (15s):** Start a trip, tap **"Arrived Safely"**, and highlight `AES-GCM` encryption, explicit consent, and strict simulated-dispatch labeling.
