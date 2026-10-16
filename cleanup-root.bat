@echo off
REM CodeInsight Analyzer - Root Directory Cleanup Script
REM This script moves old/unused files to the archive directory

echo CodeInsight Analyzer - Root Directory Cleanup
echo ==============================================
echo.

set ARCHIVE_DIR=archive
set DOCS_DIR=docs
set SCRIPTS_DIR=scripts

REM Create directories if they don't exist
if not exist "%ARCHIVE_DIR%" mkdir "%ARCHIVE_DIR%"
if not exist "%DOCS_DIR%" mkdir "%DOCS_DIR%"
if not exist "%SCRIPTS_DIR%" mkdir "%SCRIPTS_DIR%"

echo Moving old HTML files to archive...
move /Y "*.html" "%ARCHIVE_DIR%\" 2>nul

echo Moving old text documents to archive...
move /Y "New Text Document*.txt" "%ARCHIVE_DIR%\" 2>nul
move /Y "CodeInsight Analyzer.txt" "%ARCHIVE_DIR%\" 2>nul

echo Moving analysis exports to archive...
move /Y "analysis-*.json" "%ARCHIVE_DIR%\" 2>nul

echo Moving documentation to docs folder...
move /Y "*.md" "%DOCS_DIR%\" 2>nul
REM Keep essential files in root
move /Y "%DOCS_DIR%\README.md" ".\" 2>nul

echo.
echo Cleanup complete!
echo.
echo Files remaining in root should be:
echo - build.gradle.kts
echo - settings.gradle.kts  
echo - gradle.properties
echo - gradlew, gradlew.bat
echo - start-backend.bat, start-frontend.bat
echo - README.md
echo - .gitignore
echo - Directories: modules, shared, frontend, tests, gradle, build, archive, docs, scripts
echo.
pause
