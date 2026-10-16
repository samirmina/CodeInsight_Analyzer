@echo off
REM CodeInsight Analyzer - Build Script (No Daemon)
echo ====================================
echo CodeInsight Analyzer - Build
echo ====================================
echo.

echo Building project (no daemon, more memory)...
call gradlew.bat clean build --no-daemon -Xmx4096m -Dorg.gradle.jvmargs="-Xmx4096m"

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ✅ Build completed successfully!
    echo.
    echo To run the backend:
    echo   call gradlew.bat :modules:api:run
    echo.
    echo To run the frontend:
    echo   cd frontend
    echo   npm run dev
) else (
    echo.
    echo ❌ Build failed! Please check the errors above.
)

pause
