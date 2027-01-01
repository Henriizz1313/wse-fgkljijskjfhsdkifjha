@echo off
cd /d "%~dp0"
if not exist keys\bot mkdir keys\bot
type nul > keys\bot\passwort-neu
echo Fertig. Lade die Website neu und leg ein neues Passwort fest.
echo Alle sind jetzt abgemeldet.
pause
