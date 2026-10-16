# CodeInsight Analyzer - Setup Guide

## 🚀 Quick Start (3 Steps)

### Step 1: Start Everything
**Double-click this file:**
```
start.bat
```

This will:
- Start the backend (port 8082)
- Start the frontend (port 5173)
- Open both in separate terminal windows

### Step 2: Wait for Startup
Wait until you see:
```
Backend:  Responding at http://127.0.0.1:8082
Frontend: Local: http://127.0.0.1:5173/
```

### Step 3: Open Browser
Go to: **http://localhost:5173**

You should see:
- ✅ **API Status: Online** (green)
- ✅ "Start New Analysis" form
- ✅ Ready to analyze!

---

## 📁 Project Structure

```
CodeInsight_Analyzer/
├── start.bat                    ← Start everything (use this!)
├── start-backend.bat            ← Start backend only
├── start-frontend.bat           ← Start frontend only
├── cleanup-dependencies.bat     ← Clean node_modules
│
├── modules/api/                 ← Backend (Kotlin/Ktor)
│   └── src/main/kotlin/...
│
└── frontend/                    ← Frontend (React/Vite)
    ├── src/
    │   ├── App.jsx
    │   ├── components/
    │   └── services/api.js
    ├── package.json
    └── vite.config.js
```

---

## 🔧 Troubleshooting

### Problem: "API Offline" in browser

**Solution 1:** Check if backend is running
```bash
# Open browser and test:
http://localhost:8082/health
```
Should return: `OK`

**Solution 2:** Check CORS
- Backend must show: `[CORS] CORS configured`
- Frontend must use: `http://localhost:5173` (not 127.0.0.1 sometimes)

**Solution 3:** Restart everything
1. Close all terminal windows
2. Run `cleanup-dependencies.bat`
3. Run `start.bat` again

---

### Problem: Frontend won't start (npm errors)

**Solution:** Reinstall dependencies
```bash
cd frontend
rmdir /s /q node_modules
del package-lock.json
npm install
npm run dev
```

Or just run: `cleanup-dependencies.bat` then `start.bat`

---

### Problem: Port already in use

**Backend port 8082 in use:**
```bash
# Find and kill process using port 8082
netstat -ano | findstr :8082
taskkill /PID <PID> /F
```

**Frontend port 5173 in use:**
- Vite will automatically use 5174, 5175, etc.
- Just use the port shown in the terminal

---

## 📋 Manual Start (Alternative)

If `start.bat` doesn't work:

**Terminal 1 - Backend:**
```bash
cd E:\CodeInsight_Analyzer\CodeInsight_Analyzer
set SECURITY_ENABLED=false
gradlew :modules:api:run
```

**Terminal 2 - Frontend:**
```bash
cd E:\CodeInsight_Analyzer\CodeInsight_Analyzer\frontend
npm run dev
```

**Browser:** http://localhost:5173

---

## ✅ Verification Checklist

Before analyzing code, verify:

- [ ] Backend terminal shows: `Responding at http://127.0.0.1:8082`
- [ ] Frontend terminal shows: `Local: http://127.0.0.1:5173`
- [ ] Browser shows: `API Status: ✅ Online` (green)
- [ ] Both terminals are still running (not crashed)
- [ ] No error messages in browser console (F12)

---

## 🎯 Test Analysis

Try analyzing this project itself:

**Project Path:** `E:\CodeInsight_Analyzer\CodeInsight_Analyzer\modules\core`
**Project Name:** `Core Module`

Click "Start Analysis" and wait for results!

---

## 📞 Need Help?

1. **Check backend logs** - Look for errors in Terminal 1
2. **Check frontend logs** - Look for errors in Terminal 2
3. **Check browser console** - Press F12, look at Console tab
4. **Test API directly** - Visit http://localhost:8082/health

---

## 🛠️ Development

**Backend changes:** Just save - no rebuild needed (auto-reload)
**Frontend changes:** Just save - Vite hot-reloads automatically

**To build production frontend:**
```bash
cd frontend
npm run build
```

---

## 📝 Notes

- **SECURITY_ENABLED=false** - Development mode (all endpoints public)
- **SECURITY_ENABLED=true** - Production mode (requires API_KEYS)
- Frontend uses Vite proxy to forward `/api/*` to backend
- CORS is configured to allow localhost on any port (development)
