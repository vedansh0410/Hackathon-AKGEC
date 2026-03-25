# FinSight AI 🤖💰
### AI-Powered Financial Assistant for Small Businesses
> Build with TRAE · FinTech / Business Productivity Hackathon · Team Genesis

---

## 📋 Overview

FinSight AI reads bank SMS messages from your phone, automatically extracts UPI transaction details using an **AI/ML NLP pipeline**, categorises expenses, detects anomalies, and displays everything on a beautiful **React web dashboard** and **Flutter mobile app**.

**No manual entry. No bank integration needed. Just your SMS inbox.**

---

## 🏗️ Architecture

```
Flutter App (iOS/Android)
    │  Real-time SMS listener
    ▼
Spring Boot REST API (Java 21)
    │  JWT Auth · PostgreSQL · Global Error Handling
    ├──► Python ML Service (BERT NLP)
    │       └── Extracts: amount, merchant, category, UPI app
    └──► PostgreSQL Database
             └── USER · SMS_LOG · TRANSACTION · CATEGORY · NOTIFICATION · EXPORT_LOG

React Web Dashboard
    └── Charts · Analytics · Export CSV/PDF · Notifications
```

---

## 🚀 Quick Start (Docker — Recommended)

### Prerequisites
- Docker Desktop installed and running
- Ports 3000, 5000, 8080, 5432 available

### Run everything in one command:
```bash
git clone <repo-url>
cd finsight-ai
docker compose up --build
```

| Service        | URL                          |
|----------------|------------------------------|
| React Frontend | http://localhost:3000        |
| Spring Boot API| http://localhost:8080        |
| ML Service     | http://localhost:5000        |
| PostgreSQL     | localhost:5432               |

---

## 🔧 Manual Setup (Without Docker)

### 1. PostgreSQL
```bash
# Create database
psql -U postgres
CREATE DATABASE finsight_db;
CREATE USER postgres WITH PASSWORD 'Vedansh@0410';
GRANT ALL PRIVILEGES ON DATABASE finsight_db TO postgres;
\q
```

### 2. Backend (Spring Boot)
```bash
cd backend
mvn clean install -DskipTests
mvn spring-boot:run
# API available at http://localhost:8080
```

### 3. ML Service (Python)
```bash
cd ml-service
pip install -r requirements.txt
python app.py
# ML service available at http://localhost:5000
# Note: First run downloads BERT model (~500MB) - takes a few minutes
```

### 4. Frontend (React)
```bash
cd frontend
npm install
npm start
# Dashboard available at http://localhost:3000
```

### 5. Flutter App
```bash
cd flutter-app
flutter pub get
flutter run          # Connect Android device or start emulator first
```

---

## 📱 Flutter SMS Permissions (Android)

Add to `android/app/src/main/AndroidManifest.xml` (already included):
```xml
<uses-permission android:name="android.permission.RECEIVE_SMS" />
<uses-permission android:name="android.permission.READ_SMS" />
```

For real device testing, use your machine's local IP instead of `10.0.2.2`:
```dart
// In lib/services/auth_service.dart
static const String _baseUrl = 'http://192.168.1.x:8080/api';
```

---

## 🔌 API Endpoints

| Method | Endpoint                              | Description                        | Auth |
|--------|---------------------------------------|------------------------------------|------|
| POST   | `/api/auth/register`                  | Register new user                  | ❌   |
| POST   | `/api/auth/login`                     | Login, returns JWT token           | ❌   |
| POST   | `/api/transactions/parse`             | Parse UPI SMS                      | ✅   |
| GET    | `/api/transactions`                   | All transactions for user          | ✅   |
| GET    | `/api/transactions/total`             | Total expenditure                  | ✅   |
| GET    | `/api/transactions/count`             | Transaction count                  | ✅   |
| GET    | `/api/transactions/merchant-count`    | Merchant frequency map             | ✅   |
| GET    | `/api/transactions/merchant/{name}`   | Filter by merchant                 | ✅   |
| GET    | `/api/analytics/summary`             | Dashboard summary                  | ✅   |
| GET    | `/api/analytics/daily`               | Daily spend (last 30 days)         | ✅   |
| GET    | `/api/analytics/category`            | Category breakdown                 | ✅   |
| GET    | `/api/notifications`                  | Smart alerts                       | ✅   |
| GET    | `/api/notifications/unread-count`     | Unread alert count                 | ✅   |
| PUT    | `/api/notifications/{id}/read`        | Mark notification read             | ✅   |
| GET    | `/api/export/csv`                     | Export CSV                         | ✅   |
| GET    | `/api/export/pdf`                     | Export PDF report                  | ✅   |

### Sample Request
```bash
# Register
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","email":"test@example.com","password":"password123"}'

# Parse SMS
curl -X POST http://localhost:8080/api/transactions/parse \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>" \
  -d '{"smsText":"Dear UPI User, Rs.1500.00 debited from A/c XX1234 to Amazon via GooglePay."}'
```

---

## 🤖 ML Service API

| Method | Endpoint     | Description                      |
|--------|--------------|----------------------------------|
| GET    | `/health`    | Service health check             |
| POST   | `/parse`     | Parse SMS text, returns JSON     |
| POST   | `/categorise`| Classify merchant to category    |

```bash
# Parse SMS
curl -X POST http://localhost:5000/parse \
  -H "Content-Type: application/json" \
  -d '{"sms_text":"Rs.500 debited to Swiggy via PhonePe"}'

# Response:
# {"success":true,"amount":500.0,"merchant":"Swiggy","type":"debit",
#  "upi_app":"phonepe","category":"Food"}
```

---

## 🗄️ Database Schema

```
USER              ──1:N──► SMS_LOG         ──1:0..1──► TRANSACTION ──N:1──► CATEGORY
  │                                                         │
  ├──1:N──► NOTIFICATION                                    │
  ├──1:N──► ANALYTICS_REPORT                                │
  └──1:N──► EXPORT_LOG                                      │
                                                    (anomaly detection)
                                                            │
                                                    NOTIFICATION
```

---

## 🛡️ Security

- **JWT Authentication** (HS256, 24hr expiry)
- **BCrypt** password hashing (strength 10)
- **Role-based access** (ADMIN / USER)
- **Per-user data isolation** — users only see their own transactions
- **CORS** configured for frontend origins
- **Input validation** on all endpoints

---

## 📊 Features

| Feature                    | Status     | Description                                      |
|----------------------------|------------|--------------------------------------------------|
| SMS Parsing (Regex)        | ✅ Done    | Regex fallback, always works                     |
| SMS Parsing (BERT NLP)     | ✅ Done    | BERT model via HuggingFace                       |
| Expense Categorisation     | ✅ Done    | Rule-based + Zero-shot classifier               |
| UPI App Detection          | ✅ Done    | GPay, PhonePe, Paytm, BHIM                      |
| Duplicate SMS Detection    | ✅ Done    | Hash-based duplicate check                      |
| JWT Auth                   | ✅ Done    | Register, login, token validation                |
| Transaction Analytics      | ✅ Done    | Daily, category, merchant breakdown              |
| Anomaly Detection          | ✅ Done    | Z-score based spending spike detection           |
| Push Notifications         | ✅ Done    | Stored in DB, REST API                           |
| CSV Export                 | ✅ Done    | Full transaction history                         |
| PDF Export                 | ✅ Done    | Formatted report with table                      |
| React Dashboard            | ✅ Done    | Charts, tables, export                           |
| Flutter Mobile App         | ✅ Done    | SMS listener, dashboard, charts                  |
| Docker Compose             | ✅ Done    | One-command full-stack deployment                |

---

## 🏆 Team

| Member              | Roll Number     | Role        |
|---------------------|-----------------|-------------|
| Suryansh Tiwari     | 2300270100190   | Team Leader |
| Vaishnavi Shukla    | 2300270100200   | Member      |
| Vedansh Singhal     | 2300270100208   | Member      |
| Mohd Sami           | 2300270100103   | Member      |

**Team Name:** Genesis  
**Hackathon:** Build with TRAE  
**Track:** FinTech / Business Productivity

---

## 📁 Project Structure

```
finsight-ai/
├── backend/                    # Spring Boot 3.5.7 + Java 21
│   ├── src/main/java/com/finsight/
│   │   ├── config/             # Security, AppConfig
│   │   ├── controller/         # Auth, Transaction, Analytics, Export, Notification
│   │   ├── dto/                # Request/Response DTOs
│   │   ├── exception/          # Global exception handler
│   │   ├── model/              # JPA entities
│   │   ├── payload/            # ApiResponse wrapper
│   │   ├── repository/         # JPA repositories
│   │   ├── security/           # JWT provider, filter
│   │   ├── service/            # Business logic
│   │   └── util/               # FileUtil, SmsParser, AnomalyDetector
│   ├── Dockerfile
│   └── pom.xml
│
├── ml-service/                 # Python Flask + BERT NLP
│   ├── app.py                  # Flask REST API
│   ├── parser.py               # BERT + Rule-based parser
│   ├── requirements.txt
│   └── Dockerfile
│
├── frontend/                   # React 18 + Chart.js
│   ├── src/
│   │   ├── pages/              # Dashboard, Transactions, Analytics, ParseSMS, Notifications
│   │   ├── components/         # Layout, Sidebar
│   │   └── services/           # API service (axios)
│   ├── Dockerfile
│   └── package.json
│
├── flutter-app/                # Flutter (iOS & Android)
│   ├── lib/
│   │   ├── main.dart
│   │   ├── screens/            # Home, Login, Register, ParseSMS, Analytics, Notifications
│   │   └── services/           # AuthService, TransactionService
│   ├── android/AndroidManifest.xml
│   └── pubspec.yaml
│
├── docker/
│   ├── nginx.conf              # React reverse proxy config
│   └── init.sql                # PostgreSQL init script
│
├── docker-compose.yml          # Full stack orchestration
└── README.md
```
