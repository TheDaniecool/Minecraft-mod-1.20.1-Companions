@echo off
chcp 65001 >nul
cd /d "%~dp0"

title Antoxa 0.2.0 - Build
color 0B

echo ==========================================
echo        ANTOXA 0.2.0
echo        FEED YOUR ANTOXA
echo ==========================================
echo.

call ".\gradlew.bat" clean build --stacktrace > build_0.2.0.log 2>&1

if errorlevel 1 (
    color 0C
    echo.
    echo BUILD FAILED
    echo.
    type build_0.2.0.log
    echo.
    echo Log: build_0.2.0.log
) else (
    color 0A
    echo.
    echo BUILD SUCCESSFUL
    echo.
    echo Antoxa-1.20.1-0.2.0.jar
    echo.
    start "" "build\libs"
)

pause
