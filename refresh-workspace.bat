@echo off
setlocal EnableDelayedExpansion

REM Usage:
REM   refresh-workspace.bat            -> clean only
REM   refresh-workspace.bat --rebuild  -> clean + rebuild backend and frontend

set ROOT=%~dp0
cd /d "%ROOT%"

echo ============================================
echo CodeInsight - Workspace Refresh
echo ============================================
echo.

echo [1/4] Stopping Gradle daemons...
call gradlew.bat --stop >nul 2>&1

echo [2/4] Removing generated folders...
if exist ".gradle" rmdir /s /q ".gradle"
if exist "build" rmdir /s /q "build"
if exist "frontend\dist" rmdir /s /q "frontend\dist"
call gradlew.bat clean --no-daemon >nul 2>&1

if /I "%~1"=="--rebuild" (
  echo [3/4] Rebuilding backend...
  call gradlew.bat build --no-daemon
  if errorlevel 1 (
    echo.
    echo ERROR: Backend rebuild failed.
    exit /b 1
  )

  echo [4/4] Rebuilding frontend...
  cd /d "%ROOT%frontend"
  call "%ROOT%nodejs\node.exe" "%ROOT%frontend\node_modules\vite\bin\vite.js" build
  if errorlevel 1 (
    echo.
    echo ERROR: Frontend rebuild failed.
    exit /b 1
  )
)

echo.
echo Done.
echo - Backend port: http://localhost:8082
echo - Start backend: start-backend.bat
echo - Start frontend: start-frontend.bat
exit /b 0
