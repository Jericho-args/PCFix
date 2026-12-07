# 🔧 PCFix — Computer Repair Shop Management System

> **From broken hardware to ready for pickup—tracked in real time.**

**PCFix** is a full-stack web platform designed to modernize daily operations for small-to-medium computer repair shops. Instead of phone tag, sticky notes, and manual spreadsheets, customers get transparent live tracking while shop teams get a streamlined workflow from intake to invoice.

---

## ✨ What PCFix Does

### 🖥️ For Customers
- **Frictionless Intake:** Create an account and submit repair requests online with device specs, brand/model, and issue descriptions.
- **Live 6-Stage Repair Tracker:** Follow every milestone in real time without calling or visiting the shop:

      [ Received ] ──▶ [ Diagnosing ] ──▶ [ Waiting for parts ] ──▶ [ Repairing ] ──▶ [ Ready for pickup ] ──▶ [ Completed ]

- **Digital Invoices:** Access clear, itemized breakdowns of parts and labor from a dedicated customer tab.

### 🛠️ For the Repair Shop Team
- **Ticket Triage & Assignment:** Managers assign incoming tickets directly to technicians.
- **Technician Status Pipeline:** Technicians update job stages as diagnostics and repairs progress.
- **Smart Spare Parts Inventory:** Tracks stock levels, automatically deducts parts used on a repair, and flags low-stock items before shortages stall jobs.
- **Cashier Billing & Owner Analytics:** Cashiers generate parts-and-labor invoices, while owners monitor repair volume, revenue, and technician workload across custom date ranges.

---

## 🚀 Current Implementation Highlights

- **Secure Customer Authentication:** Account registration (`Full name`, `Phone number`, `Email`, `Password`) and login backed by PostgreSQL (`users` table), BCrypt password hashing, and HMAC-SHA256 Bearer tokens.
- **End-to-End Ticket Creation & Tracking:** Full persistence in PostgreSQL (`repair_tickets` table) with live status badges and an expandable 6-stage progress bar.
- **Interactive Shop-Side Role Previews:** Built-in workspace previews for `Shop manager`, `Technician`, `Inventory staff`, `Cashier`, and `Shop owner`.
- **Instant Demo Seed Data:** Automatically seeds sample preview ticket `TKT-1038` on startup for immediate testing.

---

## 🧱 Tech Stack

| Layer | Technology |
| --- | --- |
| **Frontend** | React 19, Vite 8 |
| **Backend** | Java 17, Spring Boot 4.2.0 (Spring Web MVC, Spring Data JPA, Spring Security) |
| **Database** | PostgreSQL (Supabase) |
| **Build & Tooling** | Gradle, `oxlint` |

---

## 📁 Project Structure

    PCFix/
    ├── backend/    # Spring Boot REST API, security, & PostgreSQL/JPA persistence
    └── frontend/   # React 19 + Vite 8 web client

---

## ⚡ Quick Start

### Prerequisites
- **Java 17+** with `JAVA_HOME` configured
- **Node.js & npm**
- **Supabase PostgreSQL** connection (or a local PostgreSQL instance configured in `backend/src/main/resources/application.properties`)

### 1. Configure Database Credentials
Keep secrets out of Git. Create `backend/.env` (already ignored by `backend/.gitignore`) and add your database password:

    DB_PASSWORD=your-supabase-database-password

*(Alternatively, export `DB_PASSWORD` in your terminal session.)*

### 2. Launch the Backend (`http://localhost:8080`)

**Windows (PowerShell):**

    cd backend
    .\gradlew.bat bootRun

**macOS / Linux:**

    cd backend
    ./gradlew bootRun

> Hibernate automatically updates the `users` and `repair_tickets` tables on startup and seeds `TKT-1038` if missing.

### 3. Launch the Frontend (`http://localhost:5173`)

Open a second terminal:

    cd frontend
    npm install
    npm run dev

Visit **`http://localhost:5173`** in your browser. Vite automatically proxies `/api/*` requests to `http://localhost:8080`.

---

