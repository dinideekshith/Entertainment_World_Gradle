@echo off
cd /d "%~dp0"
echo Starting Entertainment World on http://localhost:8008 with Live Reload...
call gradlew.bat bootRun --console=plain
pause
