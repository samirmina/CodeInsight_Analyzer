# Setup Guide - Node.js Portable

## Step 1: Download Node.js Portable

Download the portable version (约 50MB):

**Direct Link:**
```
https://nodejs.org/dist/v20.11.0/node-v20.11.0-win-x64.zip
```

**Alternative (newer version):**
```
https://nodejs.org/dist/v20.18.0/node-v20.18.0-win-x64.zip
```

---

## Step 2: Extract

1. Extract the ZIP file to:
   ```
   E:\CodeInsight_Analyzer\CodeInsight_Analyzer\nodejs\
   ```

2. You should see:
   ```
   nodejs/
   ├── node.exe
   ├── npm.cmd
   ├── npx.cmd
   └── ...
   ```

---

## Step 3: Add to PATH (Optional)

### Option A: Temporary (Current Session Only)
```cmd
set PATH=E:\CodeInsight_Analyzer\CodeInsight_Analyzer\nodejs;%PATH%
```

### Option B: Permanent
1. Open **System Properties** → **Environment Variables**
2. Under **User variables**, select **Path** → **Edit**
3. Click **New** and add:
   ```
   E:\CodeInsight_Analyzer\CodeInsight_Analyzer\nodejs\
   ```
4. Click **OK**

---

## Step 4: Verify Installation

Open a **NEW** Command Prompt and run:
```cmd
node --version
npm --version
```

You should see version numbers.

---

## Step 5: Install Frontend Dependencies

```cmd
cd E:\CodeInsight_Analyzer\CodeInsight_Analyzer\frontend
npm install
```

---

## Step 6: Run Development Server

```cmd
npm run dev
```

The app will be available at: **http://localhost:3000**

---

## Quick Start Script

Create `start-frontend.bat` in the project root:

```batch
@echo off
set NODEJS_PATH=%~dp0nodejs
set PATH=%NODEJS_PATH%;%PATH%
cd /d %~dp0frontend
npm run dev
pause
```

Then just double-click `start-frontend.bat` to start!

---

## Troubleshooting

### 'npm' not recognized
- Make sure you added nodejs folder to PATH
- Open a NEW command prompt after adding to PATH

### Network issues during npm install
- Try using a different network
- Use npm mirror:
  ```cmd
  set npm_config_registry=https://registry.npmmirror.com
  npm install
  ```

---

## File Size Summary

| Item | Size |
|------|------|
| Node.js Portable ZIP | ~50 MB |
| Extracted nodejs folder | ~150 MB |
| node_modules (after install) | ~200 MB |
| **Total** | **~400 MB** |
