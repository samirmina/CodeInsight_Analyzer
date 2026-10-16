# CodeInsight Analyzer - Quick Start Guide

## 🚀 Start Both Servers

### Option 1: Start Backend Only
```bash
start-backend.bat
```
Backend will run on: **http://localhost:8082**

---

### Option 2: Start Frontend Only (requires Node.js)
```bash
start-frontend.bat
```
Frontend will run on: **http://localhost:5173** (Vite default)

---

### Option 3: Start Both (in separate terminals)

**Terminal 1 - Backend:**
```bash
start-backend.bat
```

**Terminal 2 - Frontend:**
```bash
start-frontend.bat
```

---

## 📋 Prerequisites

### Backend (Required)
- ✅ JDK 21 or higher
- ✅ Gradle (wrapper included)

**Check Java:**
```bash
java --version
```

### Frontend (Optional)
- ✅ Node.js 18+ (or portable version)
- ✅ npm

**Check Node.js:**
```bash
node --version
npm --version
```

---

## 🔧 Setup Node.js Portable (if needed)

1. Download from: https://nodejs.org/dist/v20.11.0/node-v20.11.0-win-x64.zip
2. Extract to: `E:\CodeInsight_Analyzer\CodeInsight_Analyzer\nodejs\`
3. Run: `start-frontend.bat`

---

## 🧪 Test the API

Once backend is running, test with:

**Browser:**
- http://localhost:8082/health
- http://localhost:8082/api/v1/info

**Or use curl:**
```bash
curl http://localhost:8082/health
curl http://localhost:8082/api/v1/info
```

---

## 🐛 Troubleshooting

### Backend won't start
1. Check Java is installed: `java --version`
2. Check port 8082 is free
3. Run: `gradlew --stop` then try again

### Frontend shows 500 error
1. Make sure backend is running first
2. Check backend logs for errors
3. Verify project path exists

### 'npm' not recognized
- Install Node.js or use portable version
- See `SETUP_NODEJS.md` for details

---

## 📊 Default Test Project

To test the analyzer, use a Java/Kotlin project path like:
```
E:\CodeInsight_Analyzer\CodeInsight_Analyzer\modules\core
```

Or any valid Java/Kotlin project directory.

---

## 🎯 Quick Test

1. Start backend: `start-backend.bat`
2. Start frontend: `start-frontend.bat`
3. Open browser: http://localhost:5173
4. Click "Start Analysis"
5. Enter a valid project path
6. View results!

