<div align="center">

# ⚖️ LegalCaseX

### Enterprise Legal Case & Law Firm Management Platform

A full-stack, role-based practice-management system for law firms — cases, clients, hearings, documents, evidence, billing, payments, tasks, messaging, analytics and audit trails, all in one secure platform.

[![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18-61DAFB?logo=react&logoColor=black)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.6-3178C6?logo=typescript&logoColor=white)](https://www.typescriptlang.org/)
[![Vite](https://img.shields.io/badge/Vite-5.4-646CFF?logo=vite&logoColor=white)](https://vitejs.dev/)
[![License](https://img.shields.io/badge/License-MIT-green.svg)](#-license)

</div>

---

## 📑 Table of Contents

- [Overview](#-overview)
- [Key Features](#-key-features)
- [Tech Stack](#-tech-stack)
- [System Architecture](#-system-architecture)
- [Application Flow](#-application-flow)
- [Data Model](#-data-model)
- [Project Structure](#-project-structure)
- [Installation Requirements](#-installation-requirements)
- [Getting Started](#-getting-started)
- [Configuration](#-configuration)
- [Demo Accounts](#-demo-accounts)
- [API Reference](#-api-reference)
- [Build & Deployment](#-build--deployment)
- [Contributing](#-contributing)
- [License](#-license)
- [Author](#-author)

---

## 📖 Overview

**LegalCaseX** is an enterprise-grade legal practice management platform that digitizes the day-to-day operations of a law firm. It brings together case management, client relationship management, hearing schedules, document and evidence handling, invoicing, payments, task tracking, internal messaging and analytics into a single, secure, role-based web application.

The platform is built as two independently deployable services:

| Layer | Technology | Purpose |
|-------|-----------|---------|
| **Backend** | Spring Boot 3.3.5 (Java 21) | REST API, JWT security, business logic, persistence, scheduling, WebSocket |
| **Frontend** | React 18 + TypeScript + Vite | Single Page Application with role-aware dashboards |

> The backend ships with a **dev profile** using an in-memory H2 database pre-seeded with realistic synthetic demo data, so the app runs end-to-end with zero external infrastructure.

---

## ✨ Key Features

- 🔐 **Authentication & Authorization** — JWT-based login, refresh-free sessions, BCrypt password hashing, disabled-account handling and role-based access control (RBAC).
- 👥 **Role-Based Workspaces** — `SUPER_ADMIN`, `FIRM_ADMIN`, `ADVOCATE`, `LEGAL_ASSISTANT`, `FINANCE_OFFICER`, `CLIENT`.
- 📁 **Case Management** — case lifecycle, categories, priority, status, timelines and progress tracking.
- 🧑‍💼 **Client & CRM** — client profiles, contact persons, organizations and communication logs.
- ⚖️ **Lawyer Directory** — specializations, bar registration, experience, hourly rates, availability.
- 🏛️ **Courts & Hearings** — court registry, hearing schedules, outcomes and calendar tracking.
- 📄 **Documents** — versioned document management with secure storage and access logs.
- 🔎 **Evidence Vault** — evidence registry with chain-of-custody logging and hash verification.
- 💳 **Billing & Invoices** — line-item invoices, expenses and invoice lifecycle.
- 💰 **Payments** — payment recording and reconciliation against invoices.
- ✅ **Tasks** — assignable tasks with priorities, due dates and status.
- 💬 **Messaging** — real-time internal messaging over WebSocket/STOMP.
- 🔔 **Notifications** — in-app notifications plus scheduled reminder jobs.
- 📊 **Analytics** — dashboards, cases by category, monthly registrations, lawyer workload, financials and case progress.
- 🧾 **Audit Trail** — immutable audit logs and login history for compliance.
- 🏥 **Observability** — Spring Boot Actuator health/info endpoints.

---

## 🧰 Tech Stack

### Backend
- **Java 21**, **Spring Boot 3.3.5**
- Spring Web, Spring Security, Spring Data JPA
- **JWT** (jjwt 0.12.6), BCrypt
- Spring WebSocket (STOMP) for real-time messaging
- Spring Scheduler for reminders
- **H2** (dev) / **PostgreSQL** (prod)
- Redis (optional caching via `CacheConfig`)
- Springdoc OpenAPI / Swagger UI
- Lombok

### Frontend
- **React 18** + **TypeScript 5.6**
- **Vite 5**
- React Router DOM 6
- Axios (with auth interceptors)
- Recharts (analytics charts)
- Lucide React (icons)

---

## 🏗️ System Architecture

```mermaid
flowchart TB
    subgraph Client["🖥️ Browser (React SPA)"]
        UI["React 18 + TypeScript"]
        ROUTER["React Router"]
        API_CLIENT["Axios API Client<br/>(JWT interceptor)"]
    end

    subgraph Edge["🌐 Vite Dev Server / Reverse Proxy"]
        PROXY["Proxy /api & /ws<br/>→ :8081"]
    end

    subgraph Backend["⚙️ Spring Boot Backend (:8081)"]
        SEC["Security Filter Chain<br/>JWT Authentication"]
        REST["REST Controllers"]
        SVC["Service Layer"]
        REPO["Spring Data JPA Repositories"]
        WS["WebSocket / STOMP Broker"]
        SCHED["Scheduler<br/>(reminders)"]
        AUDIT["Audit & Login History"]
    end

    subgraph Data["🗄️ Data & Storage"]
        DB[("H2 (dev)<br/>PostgreSQL (prod)")]
        CACHE[("Redis<br/>(optional)")]
        FILES[("File Storage<br/>/uploads")]
    end

    UI --> ROUTER --> API_CLIENT
    API_CLIENT --> PROXY
    PROXY --> SEC
    SEC --> REST --> SVC --> REPO --> DB
    SVC --> AUDIT --> DB
    SVC --> FILES
    SVC --> CACHE
    WS <--> UI
    SCHED --> SVC
```

---

## 🔄 Application Flow

### Login & Request Lifecycle

```mermaid
flowchart TD
    A([User opens app]) --> B{Has valid JWT?}
    B -- No --> C[Login page]
    C --> D[POST /api/auth/login]
    D --> E{Credentials valid?}
    E -- No --> F[401 Invalid credentials] --> C
    E -- Yes --> G[Issue JWT + user profile]
    G --> H[Store token in localStorage]
    B -- Yes --> H
    H --> I[Load role-aware dashboard]
    I --> J[API requests with Bearer token]
    J --> K[Security filter validates JWT]
    K --> L{Authorized?}
    L -- No --> M[403 Forbidden / 401]
    L -- Yes --> N[Controller → Service → Repository]
    N --> O[(Database)]
    O --> P[JSON response]
    P --> I
```

### Case Lifecycle

```mermaid
stateDiagram-v2
    [*] --> Intake
    Intake --> Filed: Case registered
    Filed --> InProgress: Advocate assigned
    InProgress --> Hearing: Hearing scheduled
    Hearing --> InProgress: Adjourned
    Hearing --> Judgement: Final hearing
    InProgress --> Judgement
    Judgement --> Closed: Order issued
    Closed --> [*]
```

---

## 🗃️ Data Model

```mermaid
erDiagram
    USER ||--o| LAWYER : "may be"
    USER ||--o| CLIENT : "may be"
    CLIENT ||--o{ LEGAL_CASE : files
    LAWYER ||--o{ LEGAL_CASE : handles
    LEGAL_CASE ||--o{ HEARING : schedules
    LEGAL_CASE ||--o{ TASK : has
    LEGAL_CASE ||--o{ DOCUMENT : contains
    LEGAL_CASE ||--o{ EVIDENCE : contains
    LEGAL_CASE ||--o{ INVOICE : bills
    INVOICE ||--o{ INVOICE_LINE_ITEM : has
    INVOICE ||--o{ PAYMENT : paid_by
    CLIENT ||--o{ COMMUNICATION_LOG : records
    EVIDENCE ||--o{ EVIDENCE_CUSTODY_LOG : tracks
    CASE ||--o{ CASE_TIMELINE : logs
    USER ||--o{ AUDIT_LOG : generates
    USER ||--o{ LOGIN_HISTORY : has
    USER ||--o{ NOTIFICATION : receives
    USER ||--o{ MESSAGE : sends
    COURT ||--o{ HEARING : hosts

    USER {
        long id PK
        string email
        string passwordHash
        string role
    }
    LEGAL_CASE {
        long id PK
        string caseNumber
        string title
        string status
    }
    INVOICE {
        long id PK
        string invoiceNumber
        decimal total
        string status
    }
```

---

## 📂 Project Structure

```text
Legal-Case X/
├── backend/                         # Spring Boot service
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/legalcasex/
│       │   ├── LegalCaseXApplication.java
│       │   ├── analytics/           # Dashboards & charts
│       │   ├── audit/               # Audit logs & login history
│       │   ├── auth/                # Login, register, JWT
│       │   ├── billing/             # Invoices & expenses
│       │   ├── bootstrap/           # Demo data seeder
│       │   ├── cases/               # Case management
│       │   ├── clients/             # Client CRM
│       │   ├── common/              # Base entity, enums, errors
│       │   ├── config/              # Security, cache, WebSocket, OpenAPI
│       │   ├── courts/              # Court registry
│       │   ├── documents/           # Document vault
│       │   ├── evidence/            # Evidence & custody chain
│       │   ├── hearings/            # Hearing schedule
│       │   ├── lawyers/             # Lawyer directory
│       │   ├── messaging/           # Real-time messages
│       │   ├── notifications/       # Notifications & scheduler
│       │   ├── payments/            # Payments
│       │   ├── security/            # JWT filter, principal, utils
│       │   ├── tasks/               # Tasks
│       │   └── users/               # User management
│       └── resources/application.yml
│
└── frontend/                        # React SPA
    ├── package.json
    ├── vite.config.ts
    └── src/
        ├── api/                     # Axios client & types
        ├── auth/                    # Auth context
        ├── components/              # Layout, UI, Toast
        ├── pages/                   # All feature pages
        ├── App.tsx
        └── main.tsx
```

---

## ✅ Installation Requirements

| Requirement | Version | Notes |
|------------|---------|-------|
| **JDK** | 21+ | Backend runtime/compiler |
| **Maven** | 3.9+ | Backend build (or use an IDE-bundled Maven) |
| **Node.js** | 18+ (20 LTS recommended) | Frontend tooling |
| **npm** | 9+ | Frontend package manager |
| **Git** | 2.x+ | Version control |
| **PostgreSQL** *(prod only)* | 14+ | Not needed for dev (H2 in-memory) |
| **Redis** *(optional)* | 7+ | Caching; disabled by default |

> **Dev mode needs only JDK 21, Maven and Node.js.** H2, the demo data and all defaults are auto-configured.

---

## 🚀 Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/Njbalamani/LEGAL-CASE-X.git
cd "LEGAL-CASE-X"
```

### 2. Run the backend

```powershell
# Windows PowerShell
cd backend
$env:JAVA_HOME="C:\path\to\jdk-21"
$env:SERVER_PORT="8081"
$env:SPRING_PROFILES_ACTIVE="dev"
mvn clean package -DskipTests
java -jar target/legalcasex-backend.jar
```

```bash
# macOS / Linux
cd backend
export SERVER_PORT=8081
export SPRING_PROFILES_ACTIVE=dev
mvn clean package -DskipTests
java -jar target/legalcasex-backend.jar
```

Backend starts on **http://localhost:8081** — verify with:

```bash
curl http://localhost:8081/actuator/health
```

### 3. Run the frontend

```bash
cd frontend
npm install
npm run dev
```

Frontend starts on **http://localhost:5173** and proxies `/api` and `/ws` to the backend on `:8081`.

### 4. Open the app

Browse to **http://localhost:5173** and log in with a demo account below.

---

## ⚙️ Configuration

Key environment variables (see `backend/src/main/resources/application.yml`):

| Variable | Default | Description |
|----------|---------|-------------|
| `SERVER_PORT` | `8080` | Backend HTTP port (frontend proxy expects **8081**) |
| `SPRING_PROFILES_ACTIVE` | `dev` | `dev` (H2), `postgres`, `prod`, `test` |
| `JWT_SECRET` | dev secret | **Change in production** |
| `JWT_TTL_MINUTES` | `480` | Access token lifetime |
| `CORS_ALLOWED_ORIGINS` | `localhost:5173,...` | Allowed browser origins |
| `STORAGE_LOCATION` | `./uploads` | Document/evidence file storage |
| `SEED_ENABLED` | `true` (dev) | Load synthetic demo data |
| `REDIS_ENABLED` | `false` | Enable Redis caching |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost:5432/legalcasex` | PostgreSQL connection (prod) |
| `DB_USER` / `DB_PASSWORD` | `legalcasex` | PostgreSQL credentials |
| `MAIL_ENABLED` | `false` | Enable SMTP email |
| `REMINDERS_ENABLED` | `true` | Enable scheduled reminders |

---

## 🔑 Demo Accounts

The dev profile seeds realistic synthetic data (11 users, 15 clients, 14 cases, 17 invoices).

| Role | Email | Password |
|------|-------|----------|
| Super Admin | `admin@legalcasex.com` | `Admin@12345` |
| Firm Admin | `firmadmin@legalcasex.com` | `FirmAdmin@123` |
| Advocate | `aisha.rahman@legalcasex.com` | `Advocate@123` |
| Legal Assistant | `assistant@legalcasex.com` | `Assistant@123` |
| Finance Officer | `finance@legalcasex.com` | `Finance@123` |
| Client | `client@legalcasex.com` | `Client@123` |

> ⚠️ Demo credentials are for development only. Rotate or remove seeded data before any production use.

---

## 📚 API Reference

Swagger UI: **http://localhost:8081/swagger-ui.html**  
OpenAPI JSON: **http://localhost:8081/v3/api-docs**

| Module | Base Path |
|--------|-----------|
| Authentication | `/api/auth` |
| Cases | `/api/cases` |
| Clients | `/api/clients` |
| Lawyers | `/api/lawyers` |
| Courts | `/api/courts` |
| Hearings | `/api/hearings` |
| Documents | `/api/documents` |
| Evidence | `/api/evidence` |
| Invoices | `/api/invoices` |
| Payments | `/api/payments` |
| Tasks | `/api/tasks` |
| Messages | `/api/messages` |
| Notifications | `/api/notifications` |
| Users | `/api/users` |
| Analytics | `/api/analytics` |
| Audit | `/api/audit` |

**Example — login:**

```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@legalcasex.com","password":"Admin@12345"}'
```

All protected endpoints require the header:

```http
Authorization: Bearer <token>
```

---

## 📦 Build & Deployment

### Production build

```bash
# Backend
cd backend
mvn clean package -DskipTests

# Frontend
cd frontend
npm install
npm run build      # outputs to frontend/dist
```

### Backend with PostgreSQL

```bash
export SPRING_PROFILES_ACTIVE=prod
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=legalcasex
export DB_USER=legalcasex
export DB_PASSWORD=change-me
export JWT_SECRET=change-me-to-a-long-random-secret
java -jar backend/target/legalcasex-backend.jar
```

### Serving the frontend

- Serve `frontend/dist` from any static host (Nginx, Apache, Vercel, Netlify), **or**
- Build and copy `frontend/dist` into the backend's static resources to serve as a single JAR.
- Ensure `/api` and `/ws` are reverse-proxied to the backend and `CORS_ALLOWED_ORIGINS` includes the deployed origin.

### Quick production checklist

- [ ] Set a strong `JWT_SECRET`
- [ ] Use `SPRING_PROFILES_ACTIVE=prod` with PostgreSQL
- [ ] Set `SEED_ENABLED=false`
- [ ] Configure `CORS_ALLOWED_ORIGINS` for your domain
- [ ] Restrict/secure the H2 console (disabled in prod)
- [ ] Enable HTTPS at the reverse proxy
- [ ] Back up the database and `/uploads` storage

---

## 🤝 Contributing

Contributions are welcome!

1. Fork the repository
2. Create a feature branch: `git checkout -b feature/my-feature`
3. Commit your changes: `git commit -m "feat: add my feature"`
4. Push the branch: `git push origin feature/my-feature`
5. Open a Pull Request

Please keep code style consistent and add tests where appropriate.

---

## 📜 License

This project is licensed under the **MIT License**.

```text
MIT License

Copyright (c) 2026 N J Bala Manikantan

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

See the full text in [LICENSE](LICENSE).

---

## 👤 Author

**N J Bala Manikantan**

- GitHub: [@Njbalamani](https://github.com/Njbalamani)
- Repository: [LEGAL-CASE-X](https://github.com/Njbalamani/LEGAL-CASE-X)

---

<div align="center">

⭐ If you find this project useful, consider giving it a star!

Made with ❤️ by **N J Bala Manikantan**

</div>
