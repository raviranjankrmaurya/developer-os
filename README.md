---
title: Raviranjan OS
emoji: 🚀
colorFrom: blue
colorTo: indigo
sdk: docker
app_port: 7860
pinned: false
---

# Raviranjan.OS — Personal Developer Operating System & Headless CMS

> **A production-grade developer platform combining public technical portfolio, headless personal CMS, architectural decision records (ADRs), real-time external telemetry (GitHub, LeetCode, GFG), Contact Intelligence & AI Abuse Moderation, and a grounded RAG assistant.**

## 1. Quick Start (Single Command)

### Prerequisites
* Docker Engine & Docker Compose (v2.0+)

### Start Full Stack:
```bash
docker compose up --build -d
```

### Access Endpoints:
* **Public Developer OS**: `http://localhost:3000` (or `http://localhost:8080/index.html`)
* **Admin Operating System**: `http://localhost:3000/admin` (or `http://localhost:8080/admin_cms.html`)
* **Spring Boot REST APIs**: `http://localhost:8080`
* **OpenAPI 3.0 / Swagger UI**: `http://localhost:8080/swagger-ui.html`

## 2. 100% Free Production Deployment

### Option 1: Render.com (Free Web Service)
1. Sign up on [render.com](https://render.com) using GitHub (no credit card required).
2. Create **New +** -> **Web Service**.
3. Select your repository.
4. Settings:
   * **Root Directory**: `backend` (or leave empty to use root `Dockerfile`)
   * **Runtime**: `Docker`
   * **Instance Type**: `Free`
5. Add Environment Variables (from your `config.env`):
   * `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`
   * `SPRING_DATA_REDIS_HOST`, `SPRING_DATA_REDIS_PASSWORD`, `SPRING_DATA_REDIS_SSL_ENABLED`
   * `JWT_SECRET`, `GEMINI_API_KEY`
   * `GITHUB_USERNAME`, `LEETCODE_USERNAME`, `GFG_USERNAME`
6. Click **Create Web Service**. Your entire portfolio, admin CMS, and APIs will be live at `https://<your-service>.onrender.com`.

### Option 2: Hugging Face Spaces (16 GB RAM Free Docker Space)
1. Create a free account on [huggingface.co](https://huggingface.co).
2. Click **New Space** -> Space Name: `raviranjan-os` -> **Space SDK: Docker** (Blank).
3. Under **Space Settings** -> **Variables and Secrets**:
   * Add Secrets: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `SPRING_DATA_REDIS_HOST`, `SPRING_DATA_REDIS_PASSWORD`, `JWT_SECRET`, `GEMINI_API_KEY`.
4. Push this repository to your Hugging Face Space git remote or connect your GitHub repo.
5. Hugging Face builds the root `Dockerfile` and runs it on port 7860 with 16 GB RAM!

## 3. Administrator Account

There is no default account and no default password. The first `ROLE_SUPER_ADMIN` is created at
startup only when you supply a bootstrap password:

```bash
ADMIN_BOOTSTRAP_USERNAME=admin
ADMIN_BOOTSTRAP_PASSWORD='<a long random password>'
ADMIN_BOOTSTRAP_EMAIL=you@example.com
ADMIN_BOOTSTRAP_RECOVERY_EMAIL=you@example.com   # used by the credential-recovery OTP flow
ADMIN_BOOTSTRAP_MOBILE=<your mobile number>
```

If `ADMIN_BOOTSTRAP_PASSWORD` is unset and the administrator table is empty, no account is created
and the platform starts with no administrator. Existing administrators are never rewritten at
startup: their password, e-mail, mobile number and active flag are left untouched.

The admin panel is at `/admin`. The old `Ctrl + Shift + A` shortcut still opens it, but it grants
nothing without valid credentials — access control is enforced on the API, not in the browser.

JWT signing requires `JWT_SECRET` outside the `dev` profile; the application refuses to start with
an empty or publicly known secret. See `docs/SECURITY_ARCHITECTURE.md`.