@echo off
REM ============================================
REM CodeInsight Analyzer - Start Backend
REM ============================================

echo ============================================
echo CodeInsight Analyzer - Backend Server
echo ============================================
echo.

REM Set development mode - SECURITY DISABLED
set SECURITY_ENABLED=false
echo Security: DISABLED (development mode)
echo.

REM Verify the variable is set
echo [DEBUG] SECURITY_ENABLED=%SECURITY_ENABLED%
echo.

echo Starting backend on http://localhost:8082
echo Press Ctrl+C to stop
echo.

REM Start the API server with the environment variable
gradlew :modules:api:run
