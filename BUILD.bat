@echo off
cd /d "%~dp0"
echo Building Antoxa 0.4.0...
call gradlew.bat build
if errorlevel 1 (
    echo BUILD FAILED
) else (
    echo BUILD SUCCESSFUL
    echo Check build\libs
)
pause
