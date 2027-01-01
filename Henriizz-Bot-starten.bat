@echo off
title Henriizz-Bot
cd /d "%~dp0"
start "" /b cmd /c "timeout /t 2 >nul & start http://localhost:8787"
node bot\server.mjs
echo.
echo Der Bot ist aus. Du kannst das Fenster schliessen.
pause >nul
