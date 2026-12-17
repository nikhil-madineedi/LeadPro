# LeadPro — Bank Customer Recovery Management System

A full-stack **Bank Customer Recovery Management System** built with **React.js, Tailwind CSS, Java (Spring Boot), Apache POI, Spring Data JPA/Hibernate, and MySQL**.

Built to replace manual, error-prone Excel spreadsheet tracking across regional calling teams with a single Head-operated (**M Ramakrishna**) centralized recovery platform — while letting Regional Heads and telecallers continue sending their familiar daily Excel workbooks.

---

## Table of Contents

1. [What Problem This Solves & How It Helps](#what-problem-this-solves--how-it-helps)
2. [Technology Stack & Architecture](#technology-stack--architecture)
3. [What We Built — Complete Feature Breakdown](#what-we-built--complete-feature-breakdown)
   - [1. Consolidated Head Dashboard](#1-consolidated-head-dashboard)
   - [2. Two-Track Excel Upload & Change Detection](#2-two-track-excel-upload--change-detection)
   - [3. Customer Management (Dual Customer ID & Real ID)](#3-customer-management-dual-customer-id--real-id)
   - [4. Editable Regional Management & Assignment History](#4-editable-regional-management--assignment-history)
   - [5. Daily Logbook, Payments, Follow-Ups, PTP & BPTP](#5-daily-logbook-payments-follow-ups-ptp--bptp)
   - [6. Two Separate OCBC NPA Reports](#6-two-separate-ocbc-npa-reports)
   - [7. Period-Aware Reconciliation & Discrepancy Diagnostics](#7-period-aware-reconciliation--discrepancy-diagnostics)
   - [8. Flexible Excel Exports & As-Of-Date Reporting](#8-flexible-excel-exports--as-of-date-reporting)
4. [Project Structure](#project-structure)
5. [Database Schema Overview](#database-schema-overview)
6. [REST API Reference](#rest-api-reference)
7. [Setup & Running Locally](#setup--running-locally)
8. [Testing & Verification](#testing--verification)
9. [Data Security Practices](#data-security-practices)

---

## What Problem This Solves & How It Helps

Financial recovery agencies receive massive monthly bank master sheets (`7,000+` accounts, `54+` columns, duplicate headers, leading zeros on phones/pincodes) plus daily regional workbooks containing updated collections, feedback remarks, Promises to Pay (PTP), Broken Promises (BPTP), and performance MIS trackers.

### How LeadPro Helps the Agency Daily

- **Zero Manual Re-Entry**: Instead of the Head manually copying collections, PTPs, and dispositions across sheets, uploading the daily workbook stages every payment, PTP, BPTP, and calling log automatically for review and one-click approval.
- **Instant Bucket Filtering Without Data Loss**: Filters eligible `N1`, `N2`, and `N3` accounts using **strictly the first `cd_bucket` column**, while preserving both `cd_bucket` columns and every custom bank header in `customer_source_data`.
- **Automatic Daily OCBC NPA Reporting**: Automatically generates **two independent reports** inside **OCBC NPA Reports** directly from the database and uploaded workbook — keeping every date separate, versioned, and downloadable in formatted `.xlsx`.
- **Catches Spreadsheet Mistakes Before They Corrupt Numbers**:
  - Flags identical re-uploads (`fileHash` check) so the same daily workbook cannot double-count payments or create duplicate reports.
  - Compares incoming rows against saved database state to show exact **New / Modified (Previous → New) / Unchanged / Duplicate / Unmatched** counts before approval.
  - Detects real spreadsheet anomalies (for example, swapped `PTP DATE` / `AMOUNT` columns or historical month blocks left inside a workbook) without overwriting source values or silently hiding discrepancies.
- **Complete Audit & History Preservation**: Past assignments, payments, calling timelines, revised/broken PTP chains, and corrected daily reports are never overwritten or deleted — prior versions remain inspectable with timestamps.
- **No Training Overhead for Field/Caller Teams**: Regional teams do not need portal logins; only the Head operates the web dashboard while continuing to ingest regional Excel files seamlessly.

---

## Technology Stack & Architecture

| Layer | Technologies |
| :--- | :--- |
| **Frontend** | React 18, Vite, JavaScript, Tailwind CSS, Axios, React Router, Lucide Icons |
| **Backend** | Java 21, Spring Boot 3.4, Spring Web, Spring Data JPA, Hibernate, Apache POI (`SXSSFWorkbook` / `XSSFWorkbook`) |
| **Database** | MySQL 8.0 (production/Docker) & H2 in MySQL compatibility mode (`dev` profile) |
| **Architecture** | Clean layered structure: `Controller → Service → Repository → Entity → DTO` |

---

## What We Built — Complete Feature Breakdown

### 1. Consolidated Head Dashboard
- Single executive workspace operated by **M Ramakrishna** (`HEAD`).
- Displays real-time KPIs computed from database queries:
  - Total eligible customers split by **N1 / N2 / N3** buckets
  - Region-wise & Regional Head-wise allocation (assigned vs. pending/unassigned review)
  - Total collections, MTD collections, Today's collections, Validated PTP stock, Fresh PTPs, Broken PTPs (`BPTP`), and Today/Overdue follow-ups
  - Region-wise recovery performance, caller-wise performance, latest daily report snapshot, and latest import batch status.

### 2. Two-Track Excel Upload & Change Detection
Available in **Excel Upload** (`/upload`):
- **A. Main Bank NPA Master Upload**:
  - Supports `.xlsx` and `.csv` via Apache POI & UTF-8 CSV parser.
  - Reads the **first `cd_bucket`** column strictly to admit `N1`, `N2`, and `N3` accounts while excluding other buckets (`B1`, `Recovery`, etc.).
  - Preserves leading zeros (phone numbers, pincodes), duplicate column positions, all 54+ original bank columns, and custom extra columns separately in `customer_source_data`.
  - Prevents accidental duplicate customer imports across uploads.
  - Auto-assigns customers to Regional Heads using database-backed region mappings.
- **B. Daily Regional Excel Upload (7-Sheet Staging & Pre-Import Diff Review)**:
  - Supports multi-worksheet daily workbooks (`Master`, `Payment`, `PTP`, `BPTP`, `MIS`, `Feedback`, `Sheet1`) as well as flat daily CSV/Excel updates.
  - Matches customers using **`realid` (primary key)**, with fallback to `customer_id` and unique phone numbers; unresolvable rows are routed to an unmatched/manual-review queue rather than dropped.
  - **Change Detection Before Approval**:
    - Computes SHA-256 `fileHash` to detect exact re-uploads (`identicalFile` warning banner; duplicate approval blocked).
    - Categorizes every row across sheets into **New**, **Modified** (with explicit `Previous Value → New Value` table), **Unchanged (Skipped)**, **Duplicate (Skipped)**, and **Unmatched / Invalid**.
    - Skips unchanged records cleanly on approval and writes audit entries (`MODIFY_DAILY_ACTIVITY`, `SUPERSEDE_OCBC_REPORT`, `SUPERSEDE_DAILY_TRACKER`) whenever older dates/records are corrected.

### 3. Customer Management (Dual Customer ID & Real ID)
- Displays **Customer ID** and **Real ID** side by side across:
  - Customer directory table (`/customers`)
  - Detailed Customer Profile (`/customers/:id`)
  - Payment records, PTP/BPTP tables, Daily Activity logs, and Excel exports
- Backend pagination, search (`Customer Name`, `Customer ID`, `Real ID`, `Phone Number`), and multi-criteria filtering (`N1/N2/N3`, `Region`, `Regional Head`, `Caller`, `Payment Status`, `Recovery Status`, `Follow-up Date`).
- Separates immutable original bank-provided fields (`customers` & `customer_source_data`) from mutable agency recovery summaries (`customer_recovery_summaries`).

### 4. Editable Regional Management & Assignment History
- Managed under **Regional Management** (`/regions`) without hardcoded mappings:
  - **+ Add Region** modal to create new regions and assign Regional Heads.
  - Inline edit/deactivate actions to update Region Names or reassign Regional Heads.
  - Initial seeded mappings (fully editable):
    - `Andhra Pradesh` → **Meghana**
    - `Karnataka` → **Ranjitha**
    - `Kerala` → **Priya**
    - `Tamil Nadu` → **Priya**
    - `Telangana` → **Devi**
- Auto-assigns imported customers to the current Regional Head configured in MySQL for their region/state, flags unknown regions for review, and retains every historical assignment & reassignment in `customer_assignments` (`REASSIGNED`, `ACTIVE`, `Assigned By`, timestamps).

### 5. Daily Logbook, Payments, Follow-Ups, PTP & BPTP
- **Daily Logbook** (`/logbook`): Append-only chronological customer interaction timeline recording Contact Method, Contact Outcome, Recovery Status, Caller Name, Remarks, and Next Follow-Up Date (never overwrites prior logs).
- **Payments** (`/payments`): Full immutable transaction history (`payment_records`) with caller, payment type, date, and amount tracking.
- **PTP & BPTP Management** (`/ptp-bptp`):
  - Supports `Active`, `Fulfilled`, `Partial Payment`, `Broken`, and `Revised` promises.
  - Allows multiple promises per customer over time while preserving every prior promise and linking revised promises to their parent PTP.
  - **BPTP Verification Rule**: Overdue PTPs are flagged for verification — **never automatically marked Broken solely because the promise date passed**. Every BPTP is linked to its original PTP record.
- **Follow-Ups** (`/followups`): Groups scheduled follow-ups into **Overdue**, **Due Today**, **Tomorrow**, and **Upcoming**, with quick profile links.

### 6. Two Separate OCBC NPA Reports
Located under **OCBC NPA Reports** (`/ocbc-report`) as two completely independent tabs:

1. **A. OCBC NPA Daily Performance (Exact Excel-Style Daily Tables)**:
   - Renders **one complete, self-contained table per report date** in chronological order (no multi-date mixing).
   - Mirrors the Excel `Sheet1` layout:
     - `OCBC NPA` banner heading, `Report Date`, and `State` metadata bar
     - Merged grouped column headers (`State` & `Caller Name`, `Allocation` [Count / Value / Month Target], `MTD Collections` [Count / Value], `Today Collection` [Count / Value], `Tomorrow Plan` [Collection / Fresh PTP Generation], `Validated PTP Stock` [Count / Value], `ROR %`)
     - Vertically grouped State/Lead column (`rowSpan`), individual caller rows, highlighted Total row, and crisp table borders.
   - Includes **All Daily Tables** vs. **Selected Date** views, **Month** selector (for viewing previous months), **Prev/Next Date** navigation, **Compare Dates**, per-date **Version History (`v1`, `v2 Current`)**, expandable **Calculated Cross-Check**, and individual **Download Day Excel (`.xlsx`)** exporting the exact 14-column merged layout.

2. **B. Daily Collection Tracker (Independent Monthly Tracker)**:
   - Independent chronological date-by-date table from `MIS` with a **Month (`YYYY-MM`) selector**, **Caller Totals** view, bottom monthly `TOTAL` row, and separate `.xlsx` export.
   - Recomputes monthly **Cumulative Target Count & Value** cleanly from day 1 whenever an earlier date in the month is corrected (never compounding onto stale cached cumulative numbers) while retaining prior versions (`versionNumber`, `isCurrent`, `supersededAt`).

### 7. Period-Aware Reconciliation & Discrepancy Diagnostics
- Reproduces `MIS` calculations directly from `Master` and `PTP` worksheets in backend Java code rather than trusting cached formula outputs blindly.
- **Period Matching**: Ensures archived summary blocks (such as prior-month blocks left on `Sheet1`) are never falsely compared against current-month `Master`/`PTP` data.
- **Swapped Column Rescue**: Automatically detects and rescues `PTP`/`BPTP` rows where `PTP DATE` and `AMOUNT` cells were entered swapped in Excel, importing them cleanly into `ptp_records` instead of dropping them as invalid.
- **Transparent Discrepancy Table**: Never hides source mismatches or fabricates numbers; every true discrepancy shows **Report Date**, **Source Worksheet**, **Caller**, **Metric**, **Source Value**, **Calculated Value**, **Difference**, **Records Included Count/Summary**, and diagnostic explanation.

### 8. Flexible Excel Exports & As-Of-Date Reporting
Under **Download Reports** (`/reports`), the Head can filter by **Date Range**, **As-Of Date** (historical cutoff), **Region**, **Caller**, **Bucket (`N1/N2/N3`)**, **Payment Status**, and **PTP Status**, and export 13 report types to `.xlsx`:
- `N1`, `N2`, `N3`, and `All Customers` (preserving original bank columns + Customer ID + Real ID)
- `Paid & Unpaid Customers`
- `Payment History`, `PTP History`, `BPTP History`
- `Daily Activities`, `Caller Performance`, `Region Performance`
- `OCBC NPA Daily Performance`, `Daily Collection Tracker`

---

## Project Structure

```text
bank-customer-management/
├── docker-compose.yml              # MySQL 8.0 service definition
├── README.md
├── backend/                        # Spring Boot 3 + Java 21 + Apache POI + JPA
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/recovery/crm/
│       │   ├── config/             # CORS, DataSeeder (Head M Ramakrishna & initial regions), exception handling
│       │   ├── controller/         # REST API endpoints (/api/*)
│       │   ├── dto/                # Request/response payloads
│       │   ├── entity/             # 20 JPA entities (Customer, PtpRecord, OcbcPerformanceReport, etc.)
│       │   ├── repository/         # Spring Data JPA repositories
│       │   ├── security/           # Single-Head scope & non-auth guardrails
│       │   └── service/            # ExcelService, DailyExcelService, OcbcReportService, ReportService, etc.
│       ├── main/resources/
│       │   ├── application.properties
│       │   └── application-dev.properties
│       └── test/java/com/recovery/crm/
│           └── BankCustomerManagementApplicationTests.java
└── frontend/                       # React + Vite + Tailwind CSS + Axios
    ├── package.json
    └── src/
        ├── components/             # DataTable, MetricCard, StatusBadge, ReconciliationDiscrepanciesPanel, etc.
        ├── context/                # AppDataContext notifications & refresh sync
        ├── layouts/                # Sidebar & header navigation (DashboardLayout)
        ├── pages/                  # Dashboard, Customers, CustomerDetail, Regions, Logbook, Payments, PTP/BPTP, FollowUps, OcbcReport, UploadExcel, Reports, ImportHistory, Settings
        ├── services/               # Axios API client
        └── utils/                  # INR currency, number, and date formatters
```

---

## Database Schema Overview

Key MySQL tables managed via Hibernate JPA:
- `customers`, `customer_source_data`, `customer_recovery_summaries` (separates immutable bank data + raw columns from agency recovery status)
- `regions`, `employees`, `customer_assignments` (editable region-to-Regional-Head mappings and full reassignment history)
- `import_history`, `daily_excel_batches`, `audit_logs` (upload traceability, `fileHash`, change summaries, and audit events)
- `daily_activity_logs`, `payment_records`, `ptp_records`, `bptp_records` (non-destructive chronological recovery logs and linked PTP→BPTP records)
- `ocbc_performance_reports`, `ocbc_performance_rows`, `daily_collection_tracker_entries` (versioned Report A & Report B persistence with `is_current` and `version_number`)

---

## REST API Reference

| Module | Endpoints |
| :--- | :--- |
| **Health & Settings** | `GET /api/health` |
| **Dashboard** | `GET /api/dashboard/stats` |
| **Main Bank Excel** | `POST /api/excel/upload`, `GET /api/excel/history`, `GET /api/excel/history/{id}/download` |
| **Daily Regional Excel** | `POST /api/daily-excel/stage`, `POST /api/daily-excel/{id}/approve`, `POST /api/daily-excel/{id}/reject`, `GET /api/daily-excel/history`, `GET /api/daily-excel/{id}` |
| **Customers** | `GET /api/customers`, `GET /api/customers/{id}`, `GET /api/customers/filters`, `GET /api/customers/export`, `POST /api/customers/assign`, `GET /api/customers/{id}/assignments` |
| **Regions & Heads** | `GET /api/regions`, `POST /api/regions`, `PUT /api/regions/{id}`, `POST /api/regions/{id}/reassign-customers` |
| **Logbook & Follow-Ups** | `GET /api/activities`, `POST /api/customers/{id}/activities`, `GET /api/followups` |
| **Payments, PTP & BPTP** | `GET /api/payments`, `GET /api/ptp`, `POST /api/ptp`, `PUT /api/ptp/{id}/status`, `GET /api/bptp`, `POST /api/bptp` |
| **OCBC NPA Reports** | `GET /api/ocbc-reports/summary`, `GET /api/ocbc-reports/versions`, `GET /api/ocbc-reports/{id}`, `GET /api/ocbc-reports/{id}/export`, `GET /api/ocbc-reports/compare`, `GET /api/ocbc-reports/daily-tracker`, `GET /api/ocbc-reports/daily-tracker/export` |
| **Reports Export** | `GET /api/reports/preview`, `GET /api/reports/export` |

---

## Setup & Running Locally

### 1. Database (MySQL 8.0)

Start MySQL via Docker:
```bash
docker compose up -d
```
Or configure environment variables for an existing local MySQL 8.0 instance:
```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/bank_customer_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
```

### 2. Backend (Spring Boot)

```powershell
cd backend
mvn spring-boot:run
```
For standalone local verification without MySQL installed, activate the in-memory H2 `dev` profile (configured in MySQL compatibility mode):
```powershell
cd backend
$env:SPRING_PROFILES_ACTIVE="dev"
mvn spring-boot:run
```
Backend listens on `http://localhost:8080`.

### 3. Frontend (React + Vite + Tailwind CSS)

```powershell
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173`. Vite proxies `/api/*` requests to `http://localhost:8080`.

---

## Testing & Verification

Run the automated backend integration test suite (`11` test cases covering `cd_bucket` filtering, dual Customer ID/Real ID handling, Regional Head auto-assignment & history, 7-sheet daily Excel staging/approval, change detection diffing, identical re-upload rejection, Report A separate-day Excel exports, Report B monthly cumulative recalculation, period-aware OCBC reconciliation, and all 13 report previews/exports):

```powershell
cd backend
mvn test
```

Build the production frontend bundle:

```powershell
cd frontend
npm run build
```

---

## Data Security Practices

- Customer `.xlsx`, `.xls`, and `.csv` data files plus `backend/uploads/` are strictly excluded in `.gitignore` so sensitive bank customer spreadsheets are never committed to GitHub.
- Database credentials and tokens are read from environment variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `APP_AUTH_SECRET`) rather than hardcoded in source files.
- Original bank-provided source data is stored separately from daily agency edits and never overwritten by calling activity updates.
