# LeadPro — Complete Render Deployment Guide

This guide walks step by step through connecting your **React Frontend (Render Static Site)**, **Spring Boot Backend (Render Web Service via Docker)**, and an **externally hosted MySQL 8 database** so LeadPro runs completely online.

> **Important:** You do **not** need Docker installed on your laptop. Render builds `backend/Dockerfile` automatically in the cloud from your GitHub repository.

---

## Step 1: Create a Hosted MySQL 8 Database

Render natively provides PostgreSQL, not managed MySQL. Because LeadPro is built on **MySQL 8**, create a hosted MySQL 8 database using a provider such as:
- **Aiven for MySQL** (offers a free MySQL 8 tier, popular for demos)
- **Railway MySQL**, **DigitalOcean Managed MySQL**, or **AWS RDS for MySQL**

Once provisioned:
1. Create (or use the default) database schema, e.g. `leadpro_db` or `defaultdb`.
2. Note these values from your provider dashboard:
   - **Host** (e.g. `mysql-xxxx.aivencloud.com`)
   - **Port** (e.g. `3306` or custom port like `24150`)
   - **Database Name** (e.g. `defaultdb` or `bank_customer_db`)
   - **Username** (e.g. `avnadmin` or `root`)
   - **Password**
3. Build your JDBC URL:
   ```text
   jdbc:mysql://<HOST>:<PORT>/<DATABASE_NAME>?useSSL=true&allowPublicKeyRetrieval=true&serverTimezone=UTC
   ```
   *(If your MySQL user has permission to create databases, you can keep `&createDatabaseIfNotExist=true`; on Aiven/managed DBs with a pre-created `defaultdb`, omit `createDatabaseIfNotExist` and connect directly to `defaultdb`.)*

### Schema Initialization Notes
- **No manual SQL script is required.** Hibernate is configured with `spring.jpa.hibernate.ddl-auto=update` and `MySQLDialect`.
- On first startup, Spring Boot automatically creates all `20` tables (`customers`, `customer_source_data`, `regions`, `employees`, `customer_assignments`, `payment_records`, `ptp_records`, `bptp_records`, `daily_activity_logs`, `ocbc_performance_reports`, `ocbc_performance_rows`, `daily_collection_tracker_entries`, etc.) and `DataSeeder` seeds the Head (`M Ramakrishna`) plus the 5 default regions (`Andhra Pradesh`, `Karnataka`, `Kerala`, `Tamil Nadu`, `Telangana`).

---

## Step 2: Deploy the Backend Web Service on Render

Log in to your [Render Dashboard](https://dashboard.render.com/) and click **New + → Web Service**.

Enter these exact settings manually:

| Render Setting | Exact Value to Enter |
| :--- | :--- |
| **Repository** | `https://github.com/nikhil-madineedi/LeadPro` |
| **Branch** | `main` |
| **Name** | `leadpro-backend` *(or your preferred service name)* |
| **Region** | Choose the same region as your frontend/database |
| **Root Directory** | `backend` |
| **Language / Runtime** | `Docker` *(automatically uses `backend/Dockerfile`)* |
| **Instance Type** | `Free` *(for demo; note free instances sleep after inactivity)* or `Starter` |
| **Health Check Path** | `/actuator/health` |

> **Why `/actuator/health`?** Spring Boot Actuator is configured with `management.endpoint.health.show-details=never`, returning `{"status":"UP"}` (`HTTP 200`) without exposing database hosts, versions, or secrets.

### Step 2a: Add Backend Environment Variables in Render

Under **Environment Variables** on the Backend Web Service, add:

| Key | Value / Example |
| :--- | :--- |
| `DB_URL` | `jdbc:mysql://<HOST>:<PORT>/<DATABASE_NAME>?useSSL=true&allowPublicKeyRetrieval=true&serverTimezone=UTC` |
| `DB_USERNAME` | Your hosted MySQL username |
| `DB_PASSWORD` | Your hosted MySQL password |
| `CORS_ALLOWED_ORIGINS` | `https://<your-frontend-service>.onrender.com` *(exact URL from Step 3, no trailing slash)* |
| `UPLOAD_DIR` | `uploads` *(or `/var/data/leadpro-uploads` if you attach a Render Persistent Disk)* |
| `APP_AUTH_SECRET` | A long random secret string (e.g. 32+ characters) |
| `DB_POOL_MAX` | `5` *(optional; keeps connections safely within free-tier DB limits)* |

*(Do **not** manually override `PORT` unless required; Render automatically injects `PORT` and `backend/Dockerfile` passes `-Dserver.port=${PORT:-8080}` to Spring Boot.)*

### Step 2b (Optional): Persistent Disk for Uploaded Excel Files
- By default (`UPLOAD_DIR=uploads`), uploaded Excel files are saved inside `/app/uploads` in the container. On Render's ephemeral container filesystem, archived files are cleared when the service redeploys or restarts (database records in MySQL remain safe!).
- If you want archived `.xlsx` files to survive restarts on Render, attach a **Render Disk** (requires a paid Starter+ plan) mounted at `/var/data/leadpro-uploads` and set `UPLOAD_DIR=/var/data/leadpro-uploads`.

### Step 2c: Deploy & Verify Backend
1. Click **Create Web Service** and wait for the Docker build (`maven:3.9.9-eclipse-temurin-21` → `eclipse-temurin:21-jre-jammy`) to finish.
2. Copy your backend URL, e.g. `https://leadpro-backend.onrender.com`.
3. Open `https://leadpro-backend.onrender.com/actuator/health` in your browser → you should see:
   ```json
   {"status":"UP"}
   ```

---

## Step 3: Update Frontend Static Site on Render (`VITE_API_BASE_URL` & Routing)

Because your React frontend is already created as a **Render Static Site**:

1. Open your Frontend Static Site in the Render Dashboard → **Environment**.
2. Add / update:
   - **Key:** `VITE_API_BASE_URL`
   - **Value:** `https://leadpro-backend.onrender.com/api` *(replace with your exact Step 2 backend URL; omitting `/api` also works because `api.js` normalizes it automatically)*.
3. Check **Build Settings**:
   - **Root Directory:** `frontend`
   - **Build Command:** `npm install && npm run build`
   - **Publish Directory:** `dist`
4. Configure **React Router SPA Rewrite Rule** under **Redirects/Rewrites**:
   - Click **Add Rule**:
     - **Source:** `/*`
     - **Destination:** `/index.html`
     - **Action:** `Rewrite`
   *(Without this rule, refreshing pages like `/customers`, `/regions`, or `/ocbc-report` directly returns 404 on static hosting.)*
5. Click **Manual Deploy → Clear build cache & deploy** so Vite rebuilds the static bundle with the new `VITE_API_BASE_URL`.

---

## Step 4: Verify Frontend ↔ Backend ↔ MySQL Communication

1. Ensure `CORS_ALLOWED_ORIGINS` on `leadpro-backend` matches your exact deployed frontend URL (`https://<your-frontend>.onrender.com`), with `https://` and no typos.
2. Open your deployed frontend URL in the browser.
3. Go to **Settings** (`/settings`) and click **Test `/api/health`** → confirm it returns `status: "UP"` and `database: "MySQL"`.
4. Navigate to **Regional Management** (`/regions`) → verify the 5 pre-seeded regions (`Andhra Pradesh` → `Meghana`, `Karnataka` → `Ranjitha`, `Kerala` → `Priya`, `Tamil Nadu` → `Priya`, `Telangana` → `Devi`) appear from MySQL.
5. Refresh the browser while on `/ocbc-report` or `/customers` → verify the SPA rewrite loads cleanly without a 404 error.
6. Test uploading a sample Excel workbook under **Excel Upload** (`/upload`), approve a Daily Regional Excel batch, and inspect **Dashboard**, **Customers**, and **OCBC NPA Reports**.
