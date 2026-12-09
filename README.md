# MediBridge (Java OOP Edition)

**Healthcare that goes home with the patient.**

MediBridge is a care-continuity platform built in **Pure Java (JDK 24, OOP architecture)** with a **Java-served Web UI** (`web/`) and an **Interactive Java Console CLI**. It connects doctors, village health workers (ASHA), and patients beyond the clinic visit in **English, Hindi, Kannada, Tamil, and Telugu**.

---

## OOP Architecture (`src/main/java/com/medibridge/`)

- **Abstraction & Interfaces**: `Authenticatable`, `AlertRecipient`, `NotificationChannel`, `AiService`, `StateRepository<T>`
- **Inheritance & Polymorphism**:
  - `abstract class Person` → `VillageHealthWorker` and `abstract class PortalUser` → `Doctor`, `Patient`
  - `NotificationChannel` → `WhatsAppChannel`, `SmsChannel` (Strategy pattern for polymorphic dispatch)
- **Encapsulation & Behavior-Rich Enums**:
  - `BloodGroup` (encapsulates whole-blood compatibility matrix)
  - `OrderStatus` (`Requested -> Dispatched -> Delivered` state machine)
  - `Language` (`EN`, `HI`, `KN`, `TA`, `TE`)
- **Services**: `AuthService`, `ClinicalDecisionService`, `HealthParameterEvaluator`, `MessagingService`, `MessageTemplateEngine`, `EmergencyDonorHubService`, `GeminiAiClient`
- **Server & CLI**: `MediBridgeHttpServer` (`com.sun.net.httpserver.HttpServer` serving `/api/*` + `./web`) and `MediBridgeConsoleApp`

---

## Features

- **Role-Separated Portals**: Doctor Portal & Patient Portal (email/phone + password, plus Patient OTP `1234`)
- **Doctor Dashboard**: Priority critical-care patients, escalation acknowledgement, vital SVG sparklines, AI clinical summaries, supply orders (`Requested -> Dispatched -> Delivered`), appointments, custom reference range overrides, WhatsApp/SMS alert drafting & sending
- **Patient Portal**: Today focus view, Emergency SOS, Daily Check-In with voice input & auto-escalation, Medication tracker (2 consecutive missed doses auto-escalate), AI Prescription Decoder (text + image), Simple Health View (deterministic Green/Amber/Red + Class-6 plain language + read-aloud), Recovery Roadmap, Visits, Health Record Vault
- **Messaging & Alerts**: Consent enforcement, rule toggles, quiet hours (10 PM–7 AM with SOS bypass), `wa.me` / `sms:` deep links, automatic SMS fallback
- **Emergency Blood & Organ Donor Hub**: Blood compatibility matching, weighted donor ranking, eligibility check (3-month men / 4-month women gap), daily rate caps, organ donor pledge registration with Aadhaar pattern guard

---

## Getting Started (Pure Java — No Node/npm/Maven required)

```bash
cp .env.example .env      # Add your GEMINI_API_KEY (optional: WhatsApp/Twilio/MSG91 keys)
./run-java.sh test        # Compile & run all Java OOP + HTTP tests
./run-java.sh server      # Start Java HTTP server + Web UI on http://localhost:3000
./run-java.sh cli         # Start Interactive Java Console App
```

### Demo Credentials
- **Doctor**: `priya.nair@medibridge.org` / `demo-doctor-123` (or `rohan.sharma@medibridge.org`)
- **Patient**: `ramesh.gowda@patient.in` / `demo-patient-123` (or OTP phone `+91 99001 22334`, OTP `1234`)

---

## Environment Variables (`.env`)

| Variable | Purpose |
|---|---|
| `GEMINI_API_KEY` | Google Gemini API key for live AI features (runs in Offline Fallback mode if omitted) |
| `GEMINI_MODEL` | Optional model override (default: `gemini-2.5-flash`) |
| `PORT` | Java HTTP server port (default: `3000`) |
| `WHATSAPP_PHONE_NUMBER_ID`, `WHATSAPP_ACCESS_TOKEN` | Optional: real WhatsApp Business Cloud API |
| `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_FROM_NUMBER` | Optional: Twilio SMS gateway |
| `MSG91_AUTH_KEY`, `MSG91_SENDER_ID` | Optional: MSG91 SMS gateway |
