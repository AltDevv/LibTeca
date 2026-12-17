@echo off
setlocal
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0..\scripts\IniciarMySQL.ps1" %*
exit /b %ERRORLEVEL%
