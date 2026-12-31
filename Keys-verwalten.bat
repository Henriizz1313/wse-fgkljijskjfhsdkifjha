@echo off
title Henriizz Mod - Keys verwalten
cd /d "%~dp0"
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot"
set "SH=C:\Program Files\Git\bin\sh.exe"
:menu
echo.
echo   1 = Key sperren
echo   2 = Key entsperren
echo   3 = Zeigen, wer gesperrt ist
echo   4 = Fertig
set "W="
set /p "W=Deine Wahl: "
if "%W%"=="4" exit /b
if "%W%"=="3" "%SH%" tools/sperren.sh liste & goto menu
if "%W%"=="1" set "A=sperren" & goto name
if "%W%"=="2" set "A=frei" & goto name
goto menu
:name
set "N="
set /p "N=Minecraft-Name: "
if not defined N goto menu
"%SH%" tools/sperren.sh %A% "%N%"
goto menu
