@echo off
REM ============================================
REM CodeInsight Analyzer - Start Everything
REM ============================================

echo ============================================
echo CodeInsight Analyzer - Starting All Services
echo ============================================
echo.

REM Check if Java is available
java -version >nul 2>&1
if %ERRORLEVEL% neq 0 (
    echo [ERROR] Java is not installed or not in PATH
    echo Please install JDK 21 or higher
    pause
    exit /b 1
)

echo [1/3] Starting Backend...
echo.

REM Start backend in new window
start "CodeInsight Backend" cmd /k "cd /d %~dp0 && call start-backend.bat"

echo Backend is starting...
echo.
echo Waiting 15 seconds for backend to initialize...
timeout /t 15 /nobreak >nul

echo.
echo [2/3] Starting Frontend...
echo.

REM Start frontend in new window
start "CodeInsight Frontend" cmd /k "cd /d %~dp0 && call start-frontend.bat"

echo.
echo [3/3] Services Starting...
echo ============================================
echo.
echo Backend:  http://localhost:8082
echo Frontend: http://localhost:5173
echo.
echo Check the new terminal windows for status.
echo.
echo IMPORTANT: Wait for BOTH terminals to show "ready" messages
echo Then open: http://localhost:5173 in your browser
echo.
echo Press any key to exit this window...
pause >nul
