@echo off
REM CodeInsight Analyzer - Build Script
echo ====================================
echo CodeInsight Analyzer - Build
echo ====================================
echo.

echo Building project...
set ORG_GRADLE_OPTS=-Xmx4096m
call gradlew.bat clean build --no-daemon

if %ERRORLEVEL% EQU 0 (
    echo.
    echo SUCCESS: Build completed!
    echo.
    echo To run the backend:
    echo   call gradlew.bat :modules:api:run
    echo.
    echo To run the frontend:
    echo   cd frontend
    echo   npm run dev
) else (
    echo.
    echo ERROR: Build failed!
)

pause
