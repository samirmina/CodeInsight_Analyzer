@echo off
REM Set JAVA_HOME to JDK 21 (update this path if your JDK is elsewhere)
if not defined JAVA_HOME (
    set JAVA_HOME=E:\.jdks\ms-21.0.10
)

REM Check if Java exists at that path
if not exist "%JAVA_HOME%\bin\java.exe" (
    echo JAVA_HOME not set correctly. Please update the path in build.bat
    echo Looking for Java in common locations...
    
    REM Try to find Java
    if exist "C:\Program Files\Java\jdk-21\bin\java.exe" (
        set JAVA_HOME=C:\Program Files\Java\jdk-21
    ) else if exist "C:\Program Files\Java\jdk-17\bin\java.exe" (
        set JAVA_HOME=C:\Program Files\Java\jdk-17
    ) else if exist "%USERPROFILE%\.jdks\ms-21.0.10\bin\java.exe" (
        set JAVA_HOME=%USERPROFILE%\.jdks\ms-21.0.10
    ) else (
        echo Java not found. Please install JDK 21 or higher.
        exit /b 1
    )
)

echo Using JAVA_HOME: %JAVA_HOME%
echo Java version:
"%JAVA_HOME%\bin\java.exe" -version

REM Run Gradle with the correct Java
"%JAVA_HOME%\bin\java.exe" -jar gradle\wrapper\gradle-wrapper.jar %*
