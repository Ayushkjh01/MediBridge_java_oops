# MediBridge (Java OOP Edition)

*Healthcare that goes home with the patient.*

MediBridge is a care-continuity platform built in **Pure Java (JDK 24)** with a **Java-served Web UI** (`web/`) and an **Interactive Java Console CLI**. It connects doctors, village health workers (ASHA), and patients across **English, Hindi, Kannada, Tamil, and Telugu** (`EN`, `HI`, `KN`, `TA`, `TE`).

---

## Problem Statement

Care continuity often breaks down between clinic visits:
* **Fragmented follow-up:** Patients struggle to track daily check-ins, doses, and recovery steps after discharge or consultation, while doctors lack real-time visibility into missed care or worsening vitals.
* **Language & literacy barriers:** Clinical notes and prescriptions are often hard to understand in regional languages or everyday plain language.
* **Delayed alerts & emergency response:** Critical escalations, medication non-adherence, and urgent blood/donor needs require structured rules, consent checks, and fast outreach rather than ad-hoc follow-ups.

---

## Solution

MediBridge provides a unified OOP platform in pure Java (`src/`) with both a browser UI (`web/`) and a terminal interface (`MediBridgeConsoleApp`):
* **Continuous care loop:** Patients log check-ins, medications, and records while doctors triage escalations, review trends, manage appointments/supplies, and send alerts.
* **Accessible guidance:** Supports 5 languages (`EN`, `HI`, `KN`, `TA`, `TE`), simplified health indicators, read-aloud support, and AI-assisted prescription decoding / clinical summaries (with an offline fallback when `GEMINI_API_KEY` is not set).
* **Rule-driven safety & coordination:** Enforces messaging consent, quiet hours (`10 PM–7 AM` with SOS bypass), escalation triggers, and emergency blood/organ donor matching.

---

## Architecture (`src/main/java/com/medibridge/`)

* **Interfaces & Abstractions:** `Authenticatable`, `AlertRecipient`, `NotificationChannel`, `AiService`, `StateRepository<T>`
* **Inheritance & Polymorphism:** `Person` → `VillageHealthWorker`; `PortalUser` → `Doctor`, `Patient`; `NotificationChannel` → `WhatsAppChannel`, `SmsChannel` (Strategy pattern)
* **Encapsulation & State Enums:** `BloodGroup` (compatibility matrix), `OrderStatus` (`Requested` → `Dispatched` → `Delivered`), `Language` (`EN`, `HI`, `KN`, `TA`, `TE`)
* **Core Services & Entry Points:** `AuthService`, `ClinicalDecisionService`, `HealthParameterEvaluator`, `MessagingService`, `MessageTemplateEngine`, `EmergencyDonorHubService`, `GeminiAiClient`, `MediBridgeHttpServer` (`/api/*` + `./web`), and `MediBridgeConsoleApp`

---

## Key Features

* **Role-Based Portals:** Doctor and Patient login via email/phone + password, or Patient OTP (`1234`).
* **Doctor Dashboard:** Priority critical-care triage, escalation acknowledgement, vital SVG sparklines, AI clinical summaries, supply order tracking (`Requested` → `Dispatched` → `Delivered`), appointments, custom reference ranges, and WhatsApp/SMS alert drafting.
* **Patient Portal:** Daily check-ins (with voice input & auto-escalation), Emergency SOS, medication tracking (auto-escalates after 2 missed doses), AI prescription decoder (text + image), Simple Health View (Green/Amber/Red indicators, Class-6 plain language, read-aloud), recovery roadmap, visits, and health record vault.
* **Messaging & Alerts:** Consent enforcement, rule toggles, quiet hours (`10 PM–7 AM` with SOS bypass), `wa.me` / `sms:` deep links, and automatic SMS fallback.
* **Emergency Blood & Organ Donor Hub:** Blood group compatibility matching, weighted donor ranking, donation gap eligibility (`3` months for men, `4` months for women), daily rate caps, and organ donor pledge registration with Aadhaar validation.

---

## Run Locally

No Node, npm, or Maven required:

```bash
cp .env.example .env
./run-java.sh test    # Compile & run OOP + HTTP tests
./run-java.sh server  # Start Web UI & API on http://localhost:3000
./run-java.sh cli     # Launch Interactive Console App
