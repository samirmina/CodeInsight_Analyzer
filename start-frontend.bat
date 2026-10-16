@echo off
REM ============================================
REM CodeInsight Analyzer - Start Frontend
REM ============================================

echo ============================================
echo CodeInsight Analyzer - Frontend Server
echo ============================================
echo.

cd /d "%~dp0frontend"

REM Check if node_modules exists
if exist "node_modules" (
    echo [OK] Node modules found.
) else (
    echo.
    echo [!] Dependencies not found! Installing...
    echo.
    
    REM Check for portable Node.js
    if exist "nodejs\node.exe" (
        echo Using portable Node.js from: %CD%\nodejs
        echo.
        call "nodejs\node.exe" --version
        call "nodejs\npm.cmd" --version
        echo.
        echo Installing dependencies...
        call "nodejs\npm.cmd" install
    ) else (
        echo Using system Node.js...
        call node --version
        call npm --version
        echo.
        echo Installing dependencies...
        call npm install
    )
    
    echo.
    echo [OK] Installation complete!
    echo.
)

echo ============================================
echo Starting frontend development server...
echo ============================================
echo.
echo Frontend will be available at: http://localhost:5173
echo Backend API: http://localhost:8082
echo.
echo Press Ctrl+C to stop the server
echo.

REM Start the dev server using CALL to properly handle .cmd files
if exist "nodejs\node.exe" (
    call "nodejs\npm.cmd" run dev
) else (
    call npm run dev
)
