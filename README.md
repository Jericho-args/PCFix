# PCFix

**PCFix** is a web-based repair management system built for small to medium computer repair shops.

Customers can create an account, submit a repair request online with details about their device and the problem, and track the status of their repair without having to call or visit the shop. On the shop side, PCFix is designed so the owner or manager can assign incoming tickets to technicians, technicians can update each job's status as it moves from **Received** to **Diagnosing**, **Waiting for parts**, **Repairing**, **Ready for pickup**, and **Completed**, inventory staff can track spare parts stock (automatically deducting parts used in a repair and warning when stock is running low), cashiers can issue invoices covering labor and parts, and the owner can pull up reports on repair volume, revenue, and technician workload for any date range.

---

## Tech Stack

- **Backend:** Java 17, Spring Boot 4.2.0 (Spring Web MVC, Spring Data JPA, Spring Security), Gradle
- **Database:** PostgreSQL (Supabase)
- **Frontend:** React 19, Vite 8

---

## Project Structure

```text
PCFix/
├── backend/    # Spring Boot REST API & PostgreSQL/JPA persistence
└── frontend/   # React + Vite web application
```

---

## Current Features

- **Customer Authentication:** Sign up (`Full name`, `Phone number`, `Email`, `Password`) and Sign in backed by PostgreSQL (`users` table), BCrypt password hashing, and HMAC-SHA256 Bearer tokens.
- **New Repair Request:** Submit a repair ticket with device type, brand and model, issue description, and contact number (`repair_tickets` table).
- **My Repairs & Live Tracker:** View submitted tickets with status badges and expand the 6-stage repair progress bar (`Received` → `Diagnosing` → `Waiting for parts` → `Repairing` → `Ready for pickup` → `Completed`).
- **Invoices & Shop-Side Role Previews:** Customer `Invoices` tab and interactive role previews (`Shop manager`, `Technician`, `Inventory staff`, `Cashier`, `Shop owner`).

---

## Prerequisites

- **Java 17+** with `JAVA_HOME` configured
- **Node.js** and **npm**
- Access to the configured **Supabase PostgreSQL** database (or another PostgreSQL instance configured in `backend/src/main/resources/application.properties`)

---

## How to Run Locally

### 1. Configure the Backend Database Password

Do **not** commit real database passwords to Git. Create `backend/.env` (ignored by `backend/.gitignore`) with your database password:

```properties
DB_PASSWORD=your-supabase-database-password
```

*(Alternatively, set `DB_PASSWORD` as an environment variable in your shell.)*

### 2. Start the Backend (`http://localhost:8080`)

From `backend/`:

**Windows (PowerShell):**
```powershell
cd backend
.\gradlew.bat bootRun
```

**macOS / Linux:**
```bash
cd backend
./gradlew bootRun
```

On startup, Hibernate updates the `users` and `repair_tickets` tables and seeds the sample preview ticket (`TKT-1038`) if it is not yet in the database.

### 3. Start the Frontend (`http://localhost:5173`)

Open a second terminal from `frontend/`:

```powershell
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173` in your browser. Vite proxies `/api/*` requests to `http://localhost:8080`.

---

## Useful Commands

| Area | Command | Purpose |
| --- | --- | --- |
| Backend | `.\gradlew.bat test` | Run backend unit tests |
| Frontend | `npm run lint` | Run `oxlint` across frontend source files |
| Frontend | `npm run build` | Build production bundle into `frontend/dist` |

---

## API Overview

| Method | Endpoint | Auth | Description |
| --- | --- | --- | --- |
| `GET` | `/api/health` | Public | Health check |
| `POST` | `/api/auth/signup` | Public | Register a customer account |
| `POST` | `/api/auth/signin` | Public | Sign in and receive a Bearer token |
| `GET` | `/api/auth/me` | Bearer | Fetch the signed-in user's profile |
| `GET` | `/api/tickets/preview` | Public | Fetch the sample `TKT-1038` preview ticket |
| `GET` | `/api/tickets` | Bearer | List the signed-in user's repair tickets |
| `POST` | `/api/tickets` | Bearer | Create and save a new repair request |
