@echo off
REM ============================================
REM CodeInsight Analyzer - Clean Rebuild & Start
REM ============================================

echo ============================================
echo Clean Rebuild and Start Backend
echo ============================================
echo.

REM Set environment
set SECURITY_ENABLED=false

echo [1/3] Stopping Gradle daemons...
gradlew --stop

echo.
echo [2/3] Cleaning and rebuilding...
gradlew clean :modules:api:build -x test

echo.
echo [3/3] Starting backend...
gradlew :modules:api:run
