@echo off
REM ============================================
REM CodeInsight Analyzer - Cleanup Script
REM ============================================
REM This removes all node_modules and cached dependencies

echo ============================================
echo Cleaning up dependencies...
echo ============================================
echo.

echo [1/4] Removing frontend node_modules...
if exist "frontend\node_modules" (
    rmdir /s /q "frontend\node_modules"
    echo Done.
) else (
    echo Already clean.
)

echo.
echo [2/4] Removing frontend package-lock.json...
if exist "frontend\package-lock.json" (
    del /q "frontend\package-lock.json"
    echo Done.
) else (
    echo Already clean.
)

echo.
echo [3/4] Removing root node_modules (if any)...
if exist "node_modules" (
    rmdir /s /q "node_modules"
    echo Done.
) else (
    echo None found.
)

echo.
echo [4/4] Removing temporary files...
del /q "*.log" 2>nul
del /q "frontend\*.log" 2>nul
echo Done.

echo.
echo ============================================
echo Cleanup Complete!
echo ============================================
echo.
echo To reinstall dependencies:
echo   cd frontend
echo   npm install
echo.
echo Then start with:
echo   start-all.bat
echo.
pause
