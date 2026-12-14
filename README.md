<div align="center">

# 🩺 MediBridge — Java OOP Edition

**Healthcare that goes home with the patient.**

[![Live Demo](https://img.shields.io/badge/Live%20Demo-Render-0F766E?style=for-the-badge&logo=render&logoColor=white)](https://medibridge-java-oop.onrender.com/)
[![Java 24](https://img.shields.io/badge/Java-JDK%2024-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](#pure-java-oop-architecture)
[![Zero Dependencies](https://img.shields.io/badge/Dependencies-0%20External%20JARs-2563EB?style=for-the-badge)](#system-architecture)
[![Tests](https://img.shields.io/badge/Java%20Tests-62%2F62%20Passing-16A34A?style=for-the-badge)](#quick-start)
[![Languages](https://img.shields.io/badge/Languages-EN%20%7C%20HI%20%7C%20KN%20%7C%20TA%20%7C%20TE-7C3AED?style=for-the-badge)](#multilingual--accessibility)

<br />

### 🌐 Live Deployed Application: **[https://medibridge-java-oop.onrender.com/](https://medibridge-java-oop.onrender.com/)**

<sub>*Hosted on Render Free Tier — if the service is asleep after inactivity, the first page load may take ~45–60 seconds to wake up.*</sub>

</div>

---

## 📌 Problem Statement

Patients frequently miss medication doses and follow-ups due to complex medical jargon, language barriers, and poor clinic-to-home connectivity—leaving doctors unaware until a manageable illness becomes an emergency.

**MediBridge** bridges **Doctors**, **Village Health Workers (ASHA)**, and **Patients** on one shared care record in **English, हिन्दी, ಕನ್ನಡ, தமிழ், and తెలుగు**, built from the ground up using **Pure Java 24 Object-Oriented Programming (OOP)** with a Java-served Web UI and an interactive Console CLI.

---

## 🔑 Quick Demo Credentials

Try the live site at **[medibridge-java-oop.onrender.com](https://medibridge-java-oop.onrender.com/)** using any of the accounts below:

| Portal | Login Identifier | Password / OTP |
|---|---|---|
| **Doctor Portal** | `priya.nair@medibridge.org` *(or `rohan.sharma@medibridge.org`)* | `demo-doctor-123` |
| **Patient Portal (Password)** | `ramesh.gowda@patient.in` *(or `aravind.k@patient.in`)* | `demo-patient-123` |
| **Patient Portal (OTP)** | `+91 99001 22334` | OTP: `1234` |
| **Emergency Donor Hub** | *Public access — no login required* | Click **Emergency Blood & Organ Donors** |

---

## 🖼️ Platform Previews

| Doctor Clinical Dashboard | Patient Simple Health View |
|---|---|
| ![Doctor Clinical Dashboard](ppt-assets/02_doctor_clinical_dashboard.jpg) | ![Patient Simple Health View](ppt-assets/03_patient_simple_health_view.jpg) |
| *Critical-first triage, escalation banner, vital SVG sparklines & AI summary* | *Deterministic Green/Amber/Red bars, Class-6 plain language & Read-Aloud* |

| Emergency Blood & Organ Donor Hub | Pure Java 24 OOP Architecture |
|---|---|
| ![Emergency Blood & Organ Donor Hub](ppt-assets/04_emergency_donor_hub_and_messaging.jpg) | ![Java 24 OOP Architecture](ppt-assets/01_java_oop_architecture.jpg) |
| *Ranked compatible blood donors, Organ Pledge card & consent-first alerts* | *3-tier pure JDK 24 architecture serving Web UI & Console CLI* |

---

## ✨ Key Features

### 👨‍⚕️ Doctor Portal
- **Priority Critical-Care Queue**: Automatically surfaces critical patients at the top with an active escalation banner and one-click **Acknowledge**.
- **Vital Trend Sparklines**: Live SVG sparklines for Blood Pressure, Blood Sugar, and SpO2.
- **AI Clinical Summaries**: Generates concise patient trend summaries, key risks, and recommended follow-up actions via Gemini REST API (with offline fallback).
- **Supply Orders & Prescriptions**: Order medicines, lab tests, or equipment and advance status (`Requested → Dispatched → Delivered`).
- **Custom Range Overrides**: Customize per-patient BP/sugar thresholds for the patient's Simple Health View.

### 🧑‍🤝‍🧑 Patient Portal
- **Today Focus View & Emergency SOS**: Immediate view of next medicine, next appointment, latest vitals, and a 1-tap **Emergency SOS** button.
- **Simple Health View**: Color-coded **Green / Amber / Red** status computed deterministically from medical reference ranges in Java, paired with Class-6 plain-language explanations and **Read-Aloud** speech synthesis.
- **Medication Tracker & AI Prescription Decoder**: Mark doses taken/missed (2 consecutive missed doses auto-escalate to Critical Care) and decode pasted or photographed prescriptions into a daily schedule.
- **Daily Check-In with Voice Input**: Auto-escalates to Critical Care if thresholds are crossed (BP ≥ 175/110 or ≤ 85, Sugar ≥ 280 or ≤ 65, SpO2 ≤ 91%, Temp ≥ 102°F).
- **Recovery Roadmap, Visits & Health Vault**: Track milestone progress, book/reschedule/cancel appointments, and control doctor sharing per medical record.

### 📲 Consent-First Messaging & Alerts
- Explicit user consent enforcement and configurable rule toggles.
- **Quiet Hours (10 PM – 7 AM)** with automatic **Critical / SOS bypass**.
- Supports **Demo Preview**, **Send From My Phone (`wa.me` / `sms:` deep links)**, and **Provider API mode** (WhatsApp Business Cloud API, Twilio, MSG91) with **automatic SMS fallback**.

### 🩸 Emergency Blood & Organ Donor Hub
- **Blood Compatibility & Weighted Ranking**: Ranks exact & compatible donors by blood group, PIN/city distance, availability, and eligibility.
- **Configurable Medical Eligibility**: Enforces age (`18–65`), weight (`≥ 45 kg`), and donation gap rules (`3 months` men / `4 months` women).
- **Privacy & Anti-Abuse**: Masks donor phone numbers until confirmation and enforces daily request & alert caps.
- **Organ Donor Pledge**: Generates verified `MB-ODP-YYYY-XXXX` pledge cards with next-of-kin confirmation and an Aadhaar number privacy guard.

---

## 🧱 Pure Java OOP Architecture

Built **100% in standard JDK 24** with **zero external JAR dependencies** (`com.sun.net.httpserver.HttpServer`, `java.net.http.HttpClient`, custom `JsonCodec`, and `EnvLoader`).

| OOP Concept | Implementation in MediBridge (`src/main/java/com/medibridge/`) |
|---|---|
| **Abstraction & Interfaces** | `Authenticatable`, `AlertRecipient`, `NotificationChannel`, `AiService`, `StateRepository<T>` |
| **Inheritance** | `abstract class Person` → `VillageHealthWorker` & `abstract class PortalUser` → `Doctor`, `Patient` |
| **Polymorphism & Strategy** | `Person.getSummaryLine()`, `PortalUser.getRole()`, `NotificationChannel` → `WhatsAppChannel` & `SmsChannel`, `StateRepository<T>` → `InMemoryStateRepository<T>` |
| **Encapsulation** | Domain state transitions via methods (`MedicationItem.markTaken()`, `MedicationItem.markMissed()`, `Patient.escalateToCritical()`, `SupplyOrder.advanceStatus()`) |
| **Behavior-Rich Enums** | `BloodGroup` (compatibility matrix), `OrderStatus` (state machine), `Language` (`EN`, `HI`, `KN`, `TA`, `TE` metadata & prompt scripts), `RequestUrgency` (weights) |

```
163_Quantum_Leapers_Medibridge-main/
├── src/main/java/com/medibridge/
│   ├── MediBridgeApp.java              # Entrypoint (--server | --cli | --both)
│   ├── cli/MediBridgeConsoleApp.java   # Interactive Java Terminal UI
│   ├── server/MediBridgeHttpServer.java# JDK HttpServer (/api/* + static web/)
│   ├── model/                          # enums, users, clinical, health, messaging, donor
│   ├── service/                        # Auth, Clinical, HealthEvaluator, Messaging, Donor, GeminiAiClient
│   ├── repository/                     # StateRepository<T>, SeedDataFactory, StateSerializer
│   └── util/                           # JsonCodec (dependency-free), EnvLoader
├── src/test/java/com/medibridge/
│   └── MediBridgeTestRunner.java       # 62 automated Java unit & HTTP integration tests
├── web/                                # HTML5 / CSS3 / Vanilla JS frontend served by Java
├── ppt-assets/                         # Presentation slide visuals
├── Dockerfile & render.yaml            # Multi-stage Java 24 Docker + Render Blueprint
└── run-java.sh                         # One-command compile, test, server & CLI runner
```

---

## 🚀 Quick Start

### Prerequisites
- **Java JDK 24** (no Maven, Gradle, or Node.js required)

### Run Locally
```bash
# 1. Optional: configure environment keys for live Gemini AI / WhatsApp / SMS
cp .env.example .env

# 2. Compile & run all 62 Java OOP & HTTP tests
./run-java.sh test

# 3. Start the Java HTTP Server + Web UI (http://localhost:3000)
./run-java.sh server

# 4. Or launch the Interactive Java Console App in terminal
./run-java.sh cli
```

### Run with Docker
```bash
docker build -t medibridge-java .
docker run -p 3000:3000 -e GEMINI_API_KEY="your-key-here" medibridge-java
```

---

## ⚙️ Environment Variables (`.env`)

| Variable | Purpose |
|---|---|
| `GEMINI_API_KEY` | Google Gemini API key (`AIza...` AI Studio or `AQ....` Vertex Express). Runs in Offline Fallback mode if omitted. |
| `GEMINI_MODEL` | Optional model name (default: `gemini-3.5-flash-lite`) |
| `PORT` | Java HTTP server port (default: `3000`) |
| `WHATSAPP_PHONE_NUMBER_ID`, `WHATSAPP_ACCESS_TOKEN` | Optional: WhatsApp Business Cloud API (Provider Mode) |
| `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_FROM_NUMBER` | Optional: Twilio SMS Gateway |
| `MSG91_AUTH_KEY`, `MSG91_SENDER_ID` | Optional: MSG91 SMS Gateway |

---

## 🛡️ Safety & Privacy Guardrails

- **AI explains, summarizes, and translates — it never diagnoses.** Doctors remain in control of all clinical decisions.
- **Deterministic Health Status**: Green / Amber / Red classifications are computed strictly from medical reference ranges in Java (`HealthParameterEvaluator`), never decided by an LLM.
- **Consent & Data Minimization**: Automated alerts require explicit recipient consent, and donor phone numbers remain hidden until a donor confirms a request.
- **Disclaimer**: Built as an educational/hackathon care-continuity prototype using seeded demo data; not a certified medical device.

---

<div align="center">

**Team Quantum Leapers** · Built with Pure Java 24 OOP

</div>
