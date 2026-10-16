@echo off
REM Check Java Installation
echo ====================================
echo Java Installation Checker
echo ====================================
echo.

REM Check JAVA_HOME
if defined JAVA_HOME (
    echo [OK] JAVA_HOME is set: %JAVA_HOME%
    if exist "%JAVA_HOME%\bin\java.exe" (
        echo [OK] java.exe found in JAVA_HOME
        "%JAVA_HOME%\bin\java.exe" -version
    ) else (
        echo [ERROR] java.exe NOT found in JAVA_HOME
    )
) else (
    echo [WARNING] JAVA_HOME is NOT set
)

echo.

REM Check common JDK locations
echo Checking common JDK locations...
echo.

if exist "E:\.jdks\ms-21.0.10\bin\java.exe" (
    echo [FOUND] E:\.jdks\ms-21.0.10
) else (
    echo [NOT FOUND] E:\.jdks\ms-21.0.10
)

if exist "C:\Program Files\Java\jdk-21\bin\java.exe" (
    echo [FOUND] C:\Program Files\Java\jdk-21
) else (
    echo [NOT FOUND] C:\Program Files\Java\jdk-21
)

if exist "C:\Program Files\Java\jdk-17\bin\java.exe" (
    echo [FOUND] C:\Program Files\Java\jdk-17
) else (
    echo [NOT FOUND] C:\Program Files\Java\jdk-17
)

echo.
echo ====================================
echo Next Steps:
echo ====================================
echo.
echo If NO JDK found:
echo   1. Download JDK 21 from:
echo      https://www.oracle.com/java/technologies/downloads/#jdk21-windows
echo.
echo   2. Install it
echo.
echo   3. Update gradle.properties with correct path:
echo      org.gradle.java.home=C:\\Program Files\\Java\\jdk-21
echo.
echo   4. Or set JAVA_HOME environment variable
echo.

pause
