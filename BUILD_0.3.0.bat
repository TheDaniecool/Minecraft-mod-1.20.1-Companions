@echo off
chcp 65001 >nul
cd /d "%~dp0"

title Antoxa 0.3.0 - True Companion
color 0B

echo ==========================================
echo          ANTOXA 0.3.0
echo       TRUE COMPANION UPDATE
echo ==========================================
echo.
echo Compiling Forge project...
echo Please wait.
echo.

call ".\gradlew.bat" clean build --stacktrace > build_0.3.0.log 2>&1

if errorlevel 1 (
    color 0C

    echo.
    echo ==========================================
    echo             BUILD FAILED
    echo ==========================================
    echo.

    type build_0.3.0.log

    echo.
    echo Log saved to build_0.3.0.log

) else (

    color 0A

    echo.
    echo ==========================================
    echo           BUILD SUCCESSFUL
    echo ==========================================
    echo.
    echo Antoxa-1.20.1-0.3.0.jar

    start "" "build\libs"
)

pause
