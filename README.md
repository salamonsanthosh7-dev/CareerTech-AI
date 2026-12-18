# CareerTech.AI

AI-powered career intelligence SaaS starter built with React, Spring Boot, MySQL and Groq AI LLM APIs.

## Requirements
- Java 17+
- Maven 3.9+
- Node.js 20+
- MySQL 8+

## 1. Create the database
Run this in MySQL Workbench:
```sql
CREATE DATABASE careertech_ai CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

## 2. Configure backend
Open `backend/src/main/resources/application.properties`.
Set your MySQL username/password and optionally `Groq AI LLM APIs`.
Get a key from https://aistudio.google.com/app/apikey.
Never put the Groq AI LLM APIs























key in the React `.env` file.

## 3. Start backend (PowerShell)
```powershell
cd backend
mvn spring-boot:run
```
Backend: http://localhost:8080
Health check: http://localhost:8080/api/health

## 4. Start frontend (a second PowerShell window)
```powershell
cd frontend
npm install
npm run dev
```
Open the URL Vite prints, normally http://localhost:5173.

## 5. Try it
The app starts with sample career profile data. Set a target role, paste a job description, ask the assistant a question, or upload a PDF resume.
Without a Groq AI LLM APIs key, AI actions use clearly labelled demo responses. Job listings and news are loaded from public feeds where available and fall back to sample data if a feed is unavailable.

## API endpoints
- `GET /api/health`
- `GET /api/dashboard`
- `POST /api/career-goal`
- `POST /api/analyze-resume` (multipart field: `file`)
- `POST /api/job-match`
- `POST /api/assistant`
- `GET /api/jobs`
- `GET /api/news`
- `POST /api/interview`
- `GET /api/plans`

## Notes before public deployment
This is a portfolio MVP, not a production hiring or payment system. Add authentication, per-user authorization, private file storage, rate limiting, consent and retention controls, validated payment webhooks, monitoring, automated tests and a privacy policy before accepting real customer data or payments. AI scores are estimates, not actual employer ATS scores. Verify job-feed terms and availability before commercial use.
